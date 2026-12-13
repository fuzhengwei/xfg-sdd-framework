package cn.xiaofuge.trigger.http;

import cn.xiaofuge.domain.auth.service.IAuthService;
import cn.xiaofuge.domain.im.adapter.repository.IImBotRepository;
import cn.xiaofuge.domain.im.model.entity.BotEntity;
import cn.xiaofuge.types.common.AuthContext;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * 认证令牌拦截器（入站鉴权适配）
 * <p>
 * 双通道身份：
 * ① 人类用户 —— Authorization: Bearer JWT；双保险：JWT 验签/过期（TokenService）→
 *    Redis 登录态（登出/踢下线立即失效），通过后 userId 写入 AuthContext；
 * ② 外部 Agent/Bot —— X-Bot-Token 请求头（IM Bot 注册签发的机器凭证）；
 *    SHA-256 摘要比对 im_bot 表，ACTIVE 且有效则 botId 写入 AuthContext。
 * 两者互斥，Bot 通道优先（供 harness 在 WS 断线时走 HTTP 兜底）。
 * 请求结束 afterCompletion 强制清理，防止线程池复用导致的上下文泄漏。
 */
@Slf4j
@Component
public class AuthTokenInterceptor implements HandlerInterceptor {

    private static final String AUTH_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String BOT_TOKEN_HEADER = "X-Bot-Token";

    @Resource
    private IAuthService authService;

    @Resource
    private IImBotRepository imBotRepository;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // CORS 预检请求（OPTIONS）按规范不携带 Authorization 等业务凭据，
        // 直接放行交由 Spring 的 @CrossOrigin 处理器返回 200 + CORS 头，
        // 否则跨域前端（如 dsh web 插件）对鉴权接口的预检一律 401 被浏览器拦截。
        if (CorsUtils.isPreFlightRequest(request)) {
            return true;
        }

        // ① Bot 通道：X-Bot-Token 机器凭证（无人类登录态）
        String botToken = request.getHeader(BOT_TOKEN_HEADER);
        if (StringUtils.isNotBlank(botToken)) {
            BotEntity bot = imBotRepository.queryByTokenHash(sha256(botToken));
            if (null == bot || !"ACTIVE".equals(bot.getStatus())) {
                writeUnauthorized(response, "Bot Token 无效");
                return false;
            }
            AuthContext.setBotId(bot.getBotId());
            log.debug("Bot 鉴权通过. botId={} uri={}", bot.getBotId(), request.getRequestURI());
            return true;
        }

        // ② 用户通道：Bearer JWT
        String authorization = request.getHeader(AUTH_HEADER);
        if (StringUtils.isBlank(authorization) || !authorization.startsWith(BEARER_PREFIX)) {
            writeUnauthorized(response, "缺少认证令牌");
            return false;
        }

        String accessToken = authorization.substring(BEARER_PREFIX.length());
        try {
            // 验签 + 过期 + Redis 登录态；无效抛 AppException
            String userId = authService.validateAccessToken(accessToken);
            AuthContext.setUserId(userId);
            log.debug("鉴权通过. userId={} uri={}", userId, request.getRequestURI());
            return true;
        } catch (Exception e) {
            writeUnauthorized(response, e.getMessage());
            return false;
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        // 强制清理 ThreadLocal，防止线程池复用泄漏
        AuthContext.remove();
    }

    private void writeUnauthorized(HttpServletResponse response, String message) {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        try {
            response.getWriter().write("{\"code\":\"1008\",\"info\":\"" + (message == null ? "登录状态无效" : message) + "\",\"data\":null}");
        } catch (Exception e) {
            log.error("写 401 响应失败", e);
        }
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }

}
