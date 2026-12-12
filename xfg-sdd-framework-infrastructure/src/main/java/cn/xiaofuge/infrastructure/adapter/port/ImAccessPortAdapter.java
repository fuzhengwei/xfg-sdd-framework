package cn.xiaofuge.infrastructure.adapter.port;

import cn.xiaofuge.domain.im.adapter.port.IImAccessPort;
import cn.xiaofuge.infrastructure.redis.IRedisService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * IM 接入凭证 Port 实现（Redis 承载一次性握手票据，60s TTL，用后即焚）
 */
@Component
public class ImAccessPortAdapter implements IImAccessPort {

    /** 一次性握手票据 Redis 前缀（与 ImWebSocketChannelHandler 握手鉴权共用） */
    public static final String WS_TICKET_PREFIX = "im:ws:ticket:";

    /** 票据有效期（毫秒） */
    private static final long WS_TICKET_TTL_MS = 60_000L;

    @Resource
    private IRedisService redisService;

    @Override
    public String issueWsTicket(String userId) {
        String ticket = UUID.randomUUID().toString().replace("-", "");
        redisService.setValue(WS_TICKET_PREFIX + ticket, userId, WS_TICKET_TTL_MS);
        return ticket;
    }

}
