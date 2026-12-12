package cn.xiaofuge.infrastructure.socket;

import cn.xiaofuge.domain.im.adapter.repository.IImBotRepository;
import cn.xiaofuge.domain.im.model.entity.ImEventEntity;
import cn.xiaofuge.domain.im.model.entity.SocketCommandEntity;
import cn.xiaofuge.domain.im.model.valobj.MemberIdVO;
import cn.xiaofuge.domain.im.model.valobj.MemberTypeEnumVO;
import cn.xiaofuge.domain.im.service.IImSocketService;
import cn.xiaofuge.infrastructure.redis.IRedisService;
import cn.xiaofuge.infrastructure.socket.support.ImJsonCodec;
import cn.xiaofuge.infrastructure.socket.support.ImTokenDigest;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.timeout.IdleStateEvent;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;

/**
 * IM WebSocket 入站处理器
 * <p>
 * 职责：握手鉴权（一次性 ticket / Bot Token）→ 连接登记 → 上行指令解码转调
 * domain 契约 IImSocketService（业务线程池执行）→ 回写下行事件；空闲断开与注销。
 * 注意：握手鉴权为一次性开销（单次 Redis / DB 查询），在事件内同步执行可接受；
 * 常规指令一律切换到业务线程池，Netty EventLoop 内不做阻塞 IO。
 */
@Slf4j
@Component
@ChannelHandler.Sharable
public class ImWebSocketChannelHandler extends SimpleChannelInboundHandler<TextWebSocketFrame> {

    /** 一次性握手票据 Redis 前缀 */
    public static final String WS_TICKET_PREFIX = "im:ws:ticket:";

    @Resource
    private IImSocketService imSocketService;
    @Resource
    private IRedisService redisService;
    @Resource
    private IImBotRepository imBotRepository;
    @Resource
    private ImChannelManager imChannelManager;
    @Resource
    private ExecutorService imBizExecutor;

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
        // 握手完成 → 鉴权并登记
        if (evt instanceof WebSocketServerProtocolHandler.HandshakeComplete handshake) {
            MemberIdVO principal = authenticate(handshake.requestUri());
            if (null == principal) {
                writeEvent(ctx.channel(), errorEvent(null, ResponseCode.IM_WS_TICKET_INVALID));
                ctx.close();
                return;
            }
            if (!imChannelManager.register(ctx.channel(), principal.getId(), principal.getType())) {
                writeEvent(ctx.channel(), errorEvent(null, ResponseCode.IM_CONNECTION_LIMIT));
                ctx.close();
                return;
            }
            return;
        }
        // 读空闲（客户端 30s PING 保活）→ 判定假死断开
        if (evt instanceof IdleStateEvent idleStateEvent
                && io.netty.handler.timeout.IdleState.READER_IDLE == idleStateEvent.state()) {
            log.warn("IM 连接读空闲，断开. channelId={}", ctx.channel().id());
            ctx.close();
            return;
        }
        super.userEventTriggered(ctx, evt);
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, TextWebSocketFrame frame) {
        Channel channel = ctx.channel();
        ImChannelManager.SessionContext context = imChannelManager.contextOf(channel);
        if (null == context) {
            writeEvent(channel, errorEvent(null, ResponseCode.IM_WS_TICKET_INVALID));
            ctx.close();
            return;
        }
        String text = frame.text();
        // EventLoop 内只做解码，业务分发切换线程池
        SocketCommandEntity command = ImJsonCodec.parse(text, SocketCommandEntity.class);
        // PING 无阻塞 IO，直接在 EventLoop 回 PONG：业务池打满时心跳也不能延迟，避免假掉线
        if (null != command && "PING".equalsIgnoreCase(command.getType())) {
            writeEvent(channel, pongEvent(command.getReqId()));
            return;
        }
        try {
            imBizExecutor.execute(() -> {
                if (null == command || null == command.getType()) {
                    writeEvent(channel, errorEvent(null, ResponseCode.ILLEGAL_PARAMETER));
                    return;
                }
                try {
                    ImEventEntity response = imSocketService.dispatch(command, MemberIdVO.builder()
                            .id(context.memberId())
                            .type(context.memberType())
                            .build());
                    writeEvent(channel, null == response ? errorEvent(command.getReqId(), ResponseCode.UN_ERROR) : response);
                } catch (AppException e) {
                    writeEvent(channel, errorEvent(command.getReqId(), e.getCode(), e.getInfo()));
                } catch (Exception e) {
                    log.error("IM 指令处理异常. channelId={} type={}", channel.id(), command.getType(), e);
                    writeEvent(channel, errorEvent(command.getReqId(), ResponseCode.UN_ERROR));
                }
            });
        } catch (java.util.concurrent.RejectedExecutionException e) {
            // 业务池打满（AbortPolicy 快速失败）：回 SERVER_BUSY 让客户端退避重试，不吞消息
            log.warn("IM 业务线程池已满，指令被拒绝. channelId={} type={}", channel.id(),
                    null == command ? null : command.getType());
            writeEvent(channel, errorEvent(null == command ? null : command.getReqId(), ResponseCode.IM_SERVER_BUSY));
        }
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        imChannelManager.unregister(ctx.channel());
        super.channelInactive(ctx);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.warn("IM 连接异常. channelId={}", ctx.channel().id(), cause);
        ctx.close();
    }

    /**
     * 握手 URI 鉴权：/im/ws?ticket=xxx（人类）或 /im/ws?botToken=xxx（harness Bot）
     *
     * @return 成员身份；鉴权失败返回 null
     */
    private MemberIdVO authenticate(String requestUri) {
        Map<String, String> query = parseQuery(requestUri);
        // 人类用户：一次性 ws-ticket（Redis 用后即焚）
        String ticket = query.get("ticket");
        if (null != ticket && !ticket.isBlank()) {
            String key = WS_TICKET_PREFIX + ticket;
            String userId = redisService.getValue(key);
            if (null == userId || userId.isBlank()) {
                return null;
            }
            redisService.remove(key);
            return MemberIdVO.builder().id(userId).type(MemberTypeEnumVO.USER).build();
        }
        // Bot：Token 摘要比对（明文不落库）
        String botToken = query.get("botToken");
        if (null != botToken && !botToken.isBlank()) {
            cn.xiaofuge.domain.im.model.entity.BotEntity bot =
                    imBotRepository.queryByTokenHash(ImTokenDigest.sha256(botToken));
            if (null == bot || !"ACTIVE".equals(bot.getStatus())) {
                return null;
            }
            return MemberIdVO.builder().id(bot.getBotId()).type(MemberTypeEnumVO.BOT).build();
        }
        return null;
    }

    private Map<String, String> parseQuery(String uri) {
        Map<String, String> query = new HashMap<>();
        if (null == uri) {
            return query;
        }
        int idx = uri.indexOf('?');
        if (idx < 0) {
            return query;
        }
        for (String pair : uri.substring(idx + 1).split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                query.put(URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8),
                        URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8));
            }
        }
        return query;
    }

    private ImEventEntity errorEvent(String reqId, ResponseCode responseCode) {
        return errorEvent(reqId, responseCode.getCode(), responseCode.getInfo());
    }

    private ImEventEntity errorEvent(String reqId, String code, String info) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("reqId", reqId);
        payload.put("code", code);
        payload.put("info", info);
        return ImEventEntity.of("ERROR", payload);
    }

    private ImEventEntity pongEvent(String reqId) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("reqId", reqId);
        payload.put("serverTs", System.currentTimeMillis());
        return ImEventEntity.of("PONG", payload);
    }

    private void writeEvent(Channel channel, ImEventEntity event) {
        channel.writeAndFlush(new TextWebSocketFrame(ImJsonCodec.toJson(event)));
    }

}
