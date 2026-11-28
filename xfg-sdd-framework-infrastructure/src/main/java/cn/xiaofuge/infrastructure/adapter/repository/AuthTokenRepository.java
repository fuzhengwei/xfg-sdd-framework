package cn.xiaofuge.infrastructure.adapter.repository;

import cn.xiaofuge.domain.auth.adapter.repository.IAuthTokenRepository;
import cn.xiaofuge.infrastructure.redis.AuthTokenRedisDAO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Repository;

/**
 * 认证令牌仓储实现（登录态/验证码/计数/票据全部由 Redis 承载）
 */
@Repository
public class AuthTokenRepository implements IAuthTokenRepository {

    @Resource
    private AuthTokenRedisDAO authTokenRedisDAO;

    @Override
    public void saveAccessToken(String userId, String accessToken, long expireMinutes) {
        authTokenRedisDAO.saveAccessToken(userId, accessToken, expireMinutes);
    }

    @Override
    public void saveRefreshToken(String userId, String refreshToken, long expireDays) {
        authTokenRedisDAO.saveRefreshToken(userId, refreshToken, expireDays);
    }

    @Override
    public String queryUserIdByAccessToken(String accessToken) {
        return authTokenRedisDAO.queryUserIdByAccessToken(accessToken);
    }

    @Override
    public String queryUserIdByRefreshToken(String refreshToken) {
        return authTokenRedisDAO.queryUserIdByRefreshToken(refreshToken);
    }

    @Override
    public void removeAccessToken(String userId, String accessToken) {
        authTokenRedisDAO.removeAccessToken(userId, accessToken);
    }

    @Override
    public void removeRefreshToken(String userId, String refreshToken) {
        authTokenRedisDAO.removeRefreshToken(userId, refreshToken);
    }

    @Override
    public long incrLoginFailCount(String username, long lockMinutes) {
        return authTokenRedisDAO.incrLoginFailCount(username, lockMinutes);
    }

    @Override
    public void clearLoginFailCount(String username) {
        authTokenRedisDAO.clearLoginFailCount(username);
    }

    @Override
    public long queryLoginFailCount(String username) {
        return authTokenRedisDAO.queryLoginFailCount(username);
    }

    @Override
    public void saveSmsCode(String phone, String code, long expireSeconds) {
        authTokenRedisDAO.saveSmsCode(phone, code, expireSeconds);
    }

    @Override
    public String querySmsCode(String phone) {
        return authTokenRedisDAO.querySmsCode(phone);
    }

    @Override
    public boolean tryAcquireSmsSendLimit(String phone) {
        return authTokenRedisDAO.tryAcquireSmsSendLimit(phone);
    }

    @Override
    public void saveQrTicket(String ticket, String value, long expireSeconds) {
        authTokenRedisDAO.saveQrTicket(ticket, value, expireSeconds);
    }

    @Override
    public String queryQrTicket(String ticket) {
        return authTokenRedisDAO.queryQrTicket(ticket);
    }

    @Override
    public void confirmQrTicket(String ticket, String userId) {
        authTokenRedisDAO.confirmQrTicket(ticket, userId);
    }

}
