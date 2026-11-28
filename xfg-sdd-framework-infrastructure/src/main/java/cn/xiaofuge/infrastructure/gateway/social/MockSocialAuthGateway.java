package cn.xiaofuge.infrastructure.gateway.social;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 社交授权 Mock 兜底（dev 联调约定，常驻装配）
 * <p>
 * exchangeOpenId：socialCode 形如 "mock:{openId}" 直接取 openId，否则授权失败返回 null。
 * buildAuthorizeUrl：返回 mock 协议地址，便于前端联调跳转流程。
 * <p>
 * 仅当平台未配置真实渠道网关时由 Router 回落调用；生产逐渠道配置后自动失效。
 */
@Slf4j
@Component
public class MockSocialAuthGateway {

    private static final String MOCK_PREFIX = "mock:";

    public String exchangeOpenId(String platform, String socialCode) {
        if (socialCode != null && socialCode.startsWith(MOCK_PREFIX)) {
            String openId = socialCode.substring(MOCK_PREFIX.length());
            log.info("[Mock 社交] 授权码换取 openId. platform={} openId={}", platform, openId);
            return openId;
        }
        log.info("[Mock 社交] 授权失败（非法授权码）. platform={}", platform);
        return null;
    }

    public String buildAuthorizeUrl(String platform, String redirectUri) {
        log.info("[Mock 社交] 生成授权地址. platform={} redirectUri={}", platform, redirectUri);
        return String.format("mock://authorize?platform=%s&redirect_uri=%s", platform, java.net.URLEncoder.encode(
                java.util.Optional.ofNullable(redirectUri).orElse(""), java.nio.charset.StandardCharsets.UTF_8));
    }

}
