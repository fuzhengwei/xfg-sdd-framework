package cn.xiaofuge.infrastructure.adapter.port;

import cn.xiaofuge.domain.im.adapter.port.IImPushPort;
import cn.xiaofuge.domain.im.model.entity.ImEventEntity;
import cn.xiaofuge.domain.im.model.valobj.MemberIdVO;
import cn.xiaofuge.infrastructure.socket.ImChannelManager;
import cn.xiaofuge.infrastructure.socket.support.ImJsonCodec;
import io.netty.channel.Channel;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * IM 下行推送 Port 实现（Netty 通道承载，实现 domain IImPushPort）
 * <p>
 * 成员离线时静默忽略（客户端靠 seq 游标补拉），不在此层做应用层重传。
 */
@Slf4j
@Component
public class ImPushPortAdapter implements IImPushPort {

    @Resource
    private ImChannelManager imChannelManager;

    @Override
    public void push(MemberIdVO member, ImEventEntity event) {
        int delivered = deliver(imChannelManager.channelsOf(member.routeKey()), event);
        if (0 == delivered) {
            log.debug("成员离线，推送跳过. member={} type={}", member.routeKey(), event.getType());
        }
    }

    @Override
    public void broadcast(List<MemberIdVO> members, ImEventEntity event, MemberIdVO exclude) {
        String excludeRouteKey = null == exclude ? null : exclude.routeKey();        for (MemberIdVO member : members) {
            if (null != excludeRouteKey && excludeRouteKey.equals(member.routeKey())) {
                continue;
            }
            deliver(imChannelManager.channelsOf(member.routeKey()), event);
        }
    }

    @Override
    public void sendToBot(String botId, ImEventEntity event) {
        String routeKey = MemberTypeEnumHolder.BOT_ROUTE_PREFIX + botId;
        int delivered = deliver(imChannelManager.channelsOf(routeKey), event);
        if (0 == delivered) {
            log.warn("Bot 离线，触发事件未投递. botId={} type={}", botId, event.getType());
        }
    }

    @Override
    public boolean isOnline(MemberIdVO member) {
        return imChannelManager.isOnline(member.routeKey());
    }

    private int deliver(Set<Channel> channels, ImEventEntity event) {
        if (channels.isEmpty()) {
            return 0;
        }
        String json = ImJsonCodec.toJson(event);
        int delivered = 0;
        for (Channel channel : channels) {
            // 背压保护：写缓冲超水位线（慢消费者 TCP 堆积）时跳过推送，
            // 该成员由客户端 seq 游标补拉兜底，防止 ChannelOutboundBuffer 无界增长打爆堆内存
            if (channel.isActive() && channel.isWritable()) {
                channel.writeAndFlush(new TextWebSocketFrame(json));
                delivered++;
            } else if (channel.isActive()) {
                log.warn("IM 通道写缓冲已满，推送跳过（靠 seq 补拉兜底）. channelId={}", channel.id());
            }
        }
        return delivered;
    }

    /** routeKey 前缀常量（与 MemberTypeEnumVO.code 保持一致） */
    private static class MemberTypeEnumHolder {
        private static final String BOT_ROUTE_PREFIX = "BOT:";
    }

}
