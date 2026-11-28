package cn.xiaofuge.infrastructure.redis;

import cn.xiaofuge.types.common.Constants;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 认证令牌 Redis DAO
 * <p>
 * 承载登录态/刷新白名单/短信验证码/失败计数/扫码票据五类数据。
 * 令牌以 MD5 摘要作 Key 片段（避免超长 JWT 直接进 Key），Value 存 userId。
 */
@Component
public class AuthTokenRedisDAO {

    /** 短信验证码 */
    private static final String KEY_SMS_CODE = "auth:sms:code:%s";

    /** 短信发送频控（60 秒） */
    private static final String KEY_SMS_LIMIT = "auth:sms:limit:%s";

    /** 登录失败计数 */
    private static final String KEY_LOGIN_FAIL = "auth:login:fail:%s";

    /** 扫码登录票据 */
    private static final String KEY_QR_TICKET = "auth:qr:%s";

    private final StringRedisTemplate stringRedisTemplate;

    public AuthTokenRedisDAO(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    // ---------------- 令牌登录态 ----------------

    public void saveAccessToken(String userId, String accessToken, long expireMinutes) {
        // Key 不含 userId 前缀：登出/校验时无 userId 上下文也能定位
        stringRedisTemplate.opsForValue().set(accessTokenKey(accessToken), userId, expireMinutes, TimeUnit.MINUTES);
    }

    public String queryUserIdByAccessToken(String accessToken) {
        return stringRedisTemplate.opsForValue().get(accessTokenKey(accessToken));
    }

    public void removeAccessToken(String userId, String accessToken) {
        stringRedisTemplate.delete(accessTokenKey(accessToken));
    }

    public void saveRefreshToken(String userId, String refreshToken, long expireDays) {
        stringRedisTemplate.opsForValue().set(refreshTokenKey(refreshToken), userId, expireDays, TimeUnit.DAYS);
    }    public String queryUserIdByRefreshToken(String refreshToken) {
        return stringRedisTemplate.opsForValue().get(refreshTokenKey(refreshToken));
    }

    public void removeRefreshToken(String userId, String refreshToken) {
        stringRedisTemplate.delete(refreshTokenKey(refreshToken));
    }

    // ---------------- 登录失败计数 ----------------

    public long incrLoginFailCount(String attemptKey, long lockMinutes) {
        String key = String.format(KEY_LOGIN_FAIL, attemptKey);
        Long count = stringRedisTemplate.opsForValue().increment(key);
        if (count != null && count == 1) {
            // 首次失败设置窗口 TTL，窗口内累计
            stringRedisTemplate.expire(key, lockMinutes, TimeUnit.MINUTES);
        }
        return count == null ? 0 : count;
    }

    public void clearLoginFailCount(String attemptKey) {
        stringRedisTemplate.delete(String.format(KEY_LOGIN_FAIL, attemptKey));
    }

    public long queryLoginFailCount(String attemptKey) {
        String value = stringRedisTemplate.opsForValue().get(String.format(KEY_LOGIN_FAIL, attemptKey));
        return value == null ? 0 : Long.parseLong(value);
    }

    // ---------------- 短信验证码 ----------------

    public boolean tryAcquireSmsSendLimit(String phone) {
        Boolean ok = stringRedisTemplate.opsForValue().setIfAbsent(
                String.format(KEY_SMS_LIMIT, phone), Constants.SPLIT, 60, TimeUnit.SECONDS);
        return Boolean.TRUE.equals(ok);
    }

    public void saveSmsCode(String phone, String code, long expireSeconds) {
        stringRedisTemplate.opsForValue().set(String.format(KEY_SMS_CODE, phone), code, expireSeconds, TimeUnit.SECONDS);
    }

    public String querySmsCode(String phone) {
        return stringRedisTemplate.opsForValue().get(String.format(KEY_SMS_CODE, phone));
    }

    // ---------------- 扫码票据 ----------------

    public void saveQrTicket(String ticket, String value, long expireSeconds) {
        stringRedisTemplate.opsForValue().set(String.format(KEY_QR_TICKET, ticket), value, expireSeconds, TimeUnit.SECONDS);
    }

    public String queryQrTicket(String ticket) {
        return stringRedisTemplate.opsForValue().get(String.format(KEY_QR_TICKET, ticket));
    }

    public void confirmQrTicket(String ticket, String userId) {
        // 保留原 TTL 剩余时间：直接覆盖 value
        String key = String.format(KEY_QR_TICKET, ticket);
        Long ttl = stringRedisTemplate.getExpire(key, TimeUnit.SECONDS);
        stringRedisTemplate.opsForValue().set(key, userId, ttl == null ? 0 : ttl, TimeUnit.SECONDS);
    }

    // ---------------- 内部支撑 ----------------

    /**
     * 访问令牌 Key：无 userId 前缀（登出/校验时无 userId 上下文也能定位）
     */
    private String accessTokenKey(String accessToken) {
        return "auth:token:access:" + DigestUtils.md5Hex(accessToken);
    }

    private String refreshTokenKey(String refreshToken) {
        return "auth:token:refresh:" + DigestUtils.md5Hex(refreshToken);
    }

}
