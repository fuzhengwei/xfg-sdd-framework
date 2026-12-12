package cn.xiaofuge.infrastructure.socket;

import cn.xiaofuge.domain.im.model.valobj.MemberTypeEnumVO;
import io.netty.channel.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * IM 连接登记表（channelId ↔ 会话上下文 + 按成员路由）
 * <p>
 * 单实例内存实现；多端登录 = 同一成员多个 channel。
 * 线程安全：全部读写发生在 Netty EventLoop 与业务线程池，统一用并发容器。
 */
@Slf4j
@Component
public class ImChannelManager {

    /** 会话上下文：握手鉴权后绑定 */
    public record SessionContext(String memberId, MemberTypeEnumVO memberType, String routeKey) {
    }

    /** 单成员最大并发连接数（多端登录上限，防单账号连接风暴耗尽资源） */
    private static final int MAX_CHANNELS_PER_MEMBER = 8;

    /** channelId → 会话上下文 */
    private final Map<Channel, SessionContext> byChannel = new ConcurrentHashMap<>();

    /** routeKey(type:id) → channel 集合 */
    private final Map<String, Set<Channel>> byMember = new ConcurrentHashMap<>();

    /**
     * 握手鉴权通过后登记连接
     *
     * @return false = 超出单成员连接上限，调用方应关闭连接
     */
    public boolean register(Channel channel, String memberId, MemberTypeEnumVO memberType) {
        String routeKey = memberType.getCode() + ":" + memberId;
        Set<Channel> channels = byMember.computeIfAbsent(routeKey, k -> new CopyOnWriteArraySet<>());
        if (channels.size() >= MAX_CHANNELS_PER_MEMBER) {
            log.warn("IM 连接数超上限，拒绝登记. routeKey={} size={}", routeKey, channels.size());
            return false;
        }
        byChannel.put(channel, new SessionContext(memberId, memberType, routeKey));
        channels.add(channel);
        log.info("IM 连接已登记. routeKey={} channelId={} connections={}", routeKey, channel.id(), channels.size());
        return true;
    }

    /**
     * 连接关闭后注销
     */
    public void unregister(Channel channel) {
        SessionContext context = byChannel.remove(channel);
        if (null == context) {
            return;
        }
        Set<Channel> channels = byMember.get(context.routeKey());
        if (null != channels) {
            channels.remove(channel);
            if (channels.isEmpty()) {
                // 双条件删除：仅在映射仍指向本组时移除，避免与并发 register 的新建集合竞争误删
                byMember.remove(context.routeKey(), channels);
            }
        }
        log.info("IM 连接已注销. routeKey={} channelId={}", context.routeKey(), channel.id());
    }

    /**
     * 查询成员上下文
     */
    public SessionContext contextOf(Channel channel) {
        return byChannel.get(channel);
    }

    /**
     * 成员的全部在线连接
     */
    public Set<Channel> channelsOf(String routeKey) {
        return byMember.getOrDefault(routeKey, Set.of());
    }

    /**
     * 成员是否在线
     */
    public boolean isOnline(String routeKey) {
        return !byMember.getOrDefault(routeKey, Set.of()).isEmpty();
    }

}
