package cn.xiaofuge.infrastructure.socket;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolConfig;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.timeout.IdleStateHandler;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * IM Netty WebSocket 服务端（传输基础设施，等价 Redis/DAO 层级）
 * <p>
 * 职责只有连接承载：HTTP 升级 WebSocket、读空闲断开、帧读写转发；
 * 业务语义一律交由 ImWebSocketChannelHandler → domain IImSocketService。
 */
@Slf4j
@Component
public class NettyImServer {

    @Value("${im.netty.port:8901}")
    private int port;

    @Value("${im.netty.ws-path:/im/ws}")
    private String wsPath;

    @Value("${im.netty.reader-idle-seconds:90}")
    private int readerIdleSeconds;

    @Resource
    private ImWebSocketChannelHandler imWebSocketChannelHandler;

    private NioEventLoopGroup bossGroup;
    private NioEventLoopGroup workerGroup;
    private Channel serverChannel;

    @PostConstruct
    public void start() {
        bossGroup = new NioEventLoopGroup(1);
        workerGroup = new NioEventLoopGroup();
        WebSocketServerProtocolConfig protocolConfig = WebSocketServerProtocolConfig.newBuilder()
                .websocketPath(wsPath)
                // 前缀匹配：握手 URI 携带 ?ticket=xxx / ?botToken=xxx 查询参数时仍可命中
                .checkStartsWith(true)
                .allowExtensions(true)
                // 上行单帧 128KB：消息体领域层限 8000 字符，媒体消息只是 URL JSON，收紧防大帧占满业务队列
                .maxFramePayloadLength(128 * 1024)
                .build();
        ServerBootstrap bootstrap = new ServerBootstrap()
                .group(bossGroup, workerGroup)
                .channel(NioServerSocketChannel.class)
                .option(ChannelOption.SO_BACKLOG, 1024)
                .childOption(ChannelOption.SO_KEEPALIVE, true)
                // 写缓冲水位线：慢消费者（TCP 缓冲堆积）触发 isWritable=false，推送侧跳过由 seq 补拉兜底
                .childOption(ChannelOption.WRITE_BUFFER_WATER_MARK,
                        new io.netty.channel.WriteBufferWaterMark(512 * 1024, 1024 * 1024))
                .childOption(ChannelOption.CONNECT_TIMEOUT_MILLIS, 10000)
                .childHandler(new ChannelInitializer<SocketChannel>() {
                    @Override
                    protected void initChannel(SocketChannel channel) {
                        channel.pipeline()
                                .addLast(new HttpServerCodec())
                                .addLast(new HttpObjectAggregator(65536))
                                .addLast(new IdleStateHandler(readerIdleSeconds, 0, 0, TimeUnit.SECONDS))
                                .addLast(new WebSocketServerProtocolHandler(protocolConfig))
                                .addLast(imWebSocketChannelHandler);
                    }
                });
        // 独立线程启动，失败不阻断应用（IM 通道降级为不可用，HTTP 接口不受影响）
        Thread starter = new Thread(() -> {
            try {
                serverChannel = bootstrap.bind(port).sync().channel();
                log.info("IM Netty WebSocket 服务已启动. port={} path={}", port, wsPath);
            } catch (Exception e) {
                log.error("IM Netty WebSocket 服务启动失败. port={}", port, e);
            }
        }, "im-netty-starter");
        starter.setDaemon(true);
        starter.start();
    }

    @PreDestroy
    public void stop() {
        try {
            if (null != serverChannel) {
                serverChannel.close().syncUninterruptibly();
            }
        } finally {
            if (null != workerGroup) {
                workerGroup.shutdownGracefully(0, 5, TimeUnit.SECONDS);
            }
            if (null != bossGroup) {
                bossGroup.shutdownGracefully(0, 5, TimeUnit.SECONDS);
            }
            log.info("IM Netty WebSocket 服务已关闭. port={}", port);
        }
    }

}
