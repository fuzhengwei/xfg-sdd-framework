package cn.xiaofuge.domain.auth.service;

import cn.xiaofuge.domain.auth.adapter.repository.IAdminUserRepository;
import cn.xiaofuge.domain.auth.model.entity.AdminUserEntity;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;

/**
 * 管理后台登录领域服务（admin_user 表账号 + Redis 会话）
 * <p>
 * 与商城用户登录（AuthService 策略家族）隔离：仅账号密码，
 * 不透明会话令牌（Redis 承载，支持登出即时失效），无注册入口——账号由运维在数据库配置。
 */
@Slf4j
@Service
public class AdminAuthService {

    private static final String AUTH_HEADER_PREFIX = "Bearer ";
    private static final int SESSION_TOKEN_BYTES = 32;
    private static final String STATUS_ENABLE = "ENABLE";

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final SecureRandom secureRandom = new SecureRandom();

    @Resource
    private IAdminUserRepository adminUserRepository;

    @Value("${auth.admin.session-expire-minutes:120}")
    private long sessionExpireMinutes;

    @Value("${auth.admin.fail-lock-threshold:5}")
    private int failLockThreshold;

    @Value("${auth.admin.fail-lock-minutes:15}")
    private long failLockMinutes;

    /**
     * 管理员登录：BCrypt 校验 + 会话令牌签发
     *
     * @return 账号实体（token 字段承载会话令牌）
     */
    public AdminUserEntity login(String username, String rawPassword) {
        // 1. 参数完备性
        if (StringUtils.isBlank(username) || StringUtils.isBlank(rawPassword)) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "登录名或密码为空");
        }

        // 2. 失败锁定（Redis 计数，与用户登录锁定共用令牌仓储键段但独立账号空间）
        long failCount = adminUserRepository.queryLoginFailCount(username);
        if (failCount >= failLockThreshold) {
            log.warn("管理员登录触发锁定. username={}", username);
            throw new AppException(ResponseCode.AUTH_LOGIN_LOCKED.getCode(),
                    "失败次数过多，请 " + failLockMinutes + " 分钟后再试");
        }

        // 3. 装载账号（不存在与密码错误统一文案，不泄露账号存在性）
        AdminUserEntity admin = adminUserRepository.queryByUsername(username);
        if (admin == null || StringUtils.isBlank(admin.getPassword())
                || !passwordEncoder.matches(rawPassword, admin.getPassword())) {
            adminUserRepository.incrLoginFailCount(username, failLockMinutes);
            log.info("管理员登录失败. username={}", username);
            throw new AppException(ResponseCode.AUTH_PASSWORD_ERROR.getCode(), ResponseCode.AUTH_PASSWORD_ERROR.getInfo());
        }

        // 4. 状态校验
        if (!STATUS_ENABLE.equals(admin.getStatus())) {
            throw new AppException(ResponseCode.AUTH_PASSWORD_ERROR.getCode(), "账号已停用");
        }

        // 5. 签发会话令牌
        String token = generateSessionToken();
        adminUserRepository.saveSession(token, username, sessionExpireMinutes * 60);
        adminUserRepository.clearLoginFailCount(username);
        admin.setToken(token);
        log.info("管理员登录成功. username={}", username);
        return admin;
    }

    /**
     * 校验会话令牌
     *
     * @return 登录名；无效返回 null
     */
    public String validateSession(String token) {
        if (StringUtils.isBlank(token)) {
            return null;
        }
        return adminUserRepository.queryUsernameBySession(token);
    }

    /**
     * 登出
     */
    public void logout(String token) {
        if (StringUtils.isNotBlank(token)) {
            adminUserRepository.removeSession(token);
        }
    }

    /** 从 Authorization 头提取令牌（供拦截器复用） */
    public String extractToken(String authorization) {
        if (StringUtils.isBlank(authorization) || !authorization.startsWith(AUTH_HEADER_PREFIX)) {
            return null;
        }
        return authorization.substring(AUTH_HEADER_PREFIX.length());
    }

    private String generateSessionToken() {
        byte[] bytes = new byte[SESSION_TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        StringBuilder sb = new StringBuilder(SESSION_TOKEN_BYTES * 2);
        for (byte b : bytes) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16)).append(Character.forDigit((b & 0xF), 16));
        }
        return sb.toString();
    }

}
