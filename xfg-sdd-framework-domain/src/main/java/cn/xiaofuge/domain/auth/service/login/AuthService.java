package cn.xiaofuge.domain.auth.service.login;

import cn.xiaofuge.domain.auth.adapter.port.ISmsSendPort;
import cn.xiaofuge.domain.auth.adapter.port.ISocialAuthPort;
import cn.xiaofuge.domain.auth.adapter.repository.IAuthTokenRepository;
import cn.xiaofuge.domain.auth.adapter.repository.IUserRepository;
import cn.xiaofuge.domain.auth.model.aggregate.UserAggregate;
import cn.xiaofuge.domain.auth.model.entity.AuthTokenEntity;
import cn.xiaofuge.domain.auth.model.entity.LoginCommandEntity;
import cn.xiaofuge.domain.auth.model.entity.RegisterCommandEntity;
import cn.xiaofuge.domain.auth.model.entity.UserEntity;
import cn.xiaofuge.domain.auth.model.valobj.LoginTypeEnumVO;
import cn.xiaofuge.domain.auth.model.valobj.UserStatusEnumVO;
import cn.xiaofuge.domain.auth.service.IAuthService;
import cn.xiaofuge.domain.auth.service.login.factory.LoginStrategyFactory;
import cn.xiaofuge.domain.auth.service.token.TokenService;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;

/**
 * 认证领域服务实现
 * <p>
 * 登录校验走策略工厂路由（策略模式）；注册/发码/用户信息为轻量领域能力，
 * 不做流程编排。令牌能力统一委托 {@link TokenService}。
 */
@Slf4j
@Service
public class AuthService implements IAuthService {

    /** 业务用户ID长度（随机生成，与自增主键解耦） */
    private static final int USER_ID_LENGTH = 12;

    /** 短信验证码有效期（秒） */
    private static final long SMS_CODE_EXPIRE_SECONDS = 300;

    /** 短信发送频控窗口（秒） */
    private static final long SMS_SEND_LIMIT_SECONDS = 60;

    private final LoginStrategyFactory loginStrategyFactory;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final SecureRandom secureRandom = new SecureRandom();

    @Resource
    private IUserRepository userRepository;

    @Resource
    private IAuthTokenRepository authTokenRepository;

    @Resource
    private ISmsSendPort smsSendPort;

    @Resource
    private ISocialAuthPort socialAuthPort;

    @Resource
    private TokenService tokenService;

    public AuthService(LoginStrategyFactory loginStrategyFactory) {
        this.loginStrategyFactory = loginStrategyFactory;
    }

    @Override
    public UserAggregate verifyIdentity(LoginCommandEntity command) {
        LoginTypeEnumVO loginType = LoginTypeEnumVO.matches(command.getLoginType());
        if (loginType == null) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "不支持的登录方式：" + command.getLoginType());
        }
        return loginStrategyFactory.apply(loginType, command);
    }

    @Override
    public String register(RegisterCommandEntity command) {
        // 1. 参数完备性
        if (StringUtils.isBlank(command.getUsername()) || StringUtils.isBlank(command.getPassword())) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "登录名或密码为空");
        }
        if (command.getPassword().length() < 6) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "密码长度不足 6 位");
        }

        // 2. 用户名唯一校验
        if (userRepository.queryByUsername(command.getUsername()) != null) {
            throw new AppException(ResponseCode.AUTH_USER_EXIST.getCode(), ResponseCode.AUTH_USER_EXIST.getInfo());
        }

        // 3. BCrypt 加密 + 创建
        UserAggregate user = UserAggregate.builder()
                .userId(generateUserId())
                .username(command.getUsername())
                .password(passwordEncoder.encode(command.getPassword()))
                .nickname(StringUtils.defaultIfBlank(command.getNickname(), command.getUsername()))
                .phone(StringUtils.trimToNull(command.getPhone()))
                .status(UserStatusEnumVO.NORMAL)
                .build();
        String userId = userRepository.createUser(user);
        log.info("用户注册完成. userId={} username={}", userId, command.getUsername());
        return userId;
    }

    @Override
    public void sendSmsCode(String phone) {
        if (StringUtils.isBlank(phone)) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "手机号为空");
        }
        // 60 秒频控
        if (!authTokenRepository.tryAcquireSmsSendLimit(phone)) {
            throw new AppException(ResponseCode.AUTH_SMS_SEND_LIMIT.getCode(), ResponseCode.AUTH_SMS_SEND_LIMIT.getInfo());
        }
        // 6 位数字验证码，Redis 5 分钟有效；实际发送经短信防腐层
        String code = String.format("%06d", secureRandom.nextInt(1_000_000));
        authTokenRepository.saveSmsCode(phone, code, SMS_CODE_EXPIRE_SECONDS);
        smsSendPort.sendSmsCode(phone, code);
        log.info("短信验证码发送完成. phone={}", phone);
    }

    @Override
    public String buildSocialAuthorizeUrl(String platform, String redirectUri) {
        if (StringUtils.isBlank(platform)) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "社交平台标识为空");
        }
        String authorizeUrl = socialAuthPort.buildAuthorizeUrl(platform, redirectUri);
        if (authorizeUrl == null) {
            log.info("社交平台未配置授权地址. platform={}", platform);
        }
        return authorizeUrl;
    }

    @Override
    public void bindSocial(String userId, String platform, String socialCode) {
        // 1. 参数完备性（userId 由登录态 AuthContext 下发，不可伪造）
        if (StringUtils.isBlank(userId) || StringUtils.isBlank(platform) || StringUtils.isBlank(socialCode)) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "绑定参数为空");
        }
        // 2. 授权码换平台唯一标识（防腐层隔离 OAuth 细节；mock 环境约定 mock:{openId}）
        String openId = socialAuthPort.exchangeOpenId(platform, socialCode);
        if (StringUtils.isBlank(openId)) {
            log.info("社交绑定授权失败. userId={} platform={}", userId, platform);
            throw new AppException(ResponseCode.AUTH_SOCIAL_AUTH_FAIL.getCode(), ResponseCode.AUTH_SOCIAL_AUTH_FAIL.getInfo());
        }
        // 3. 建立绑定关系（platform+open_id 唯一约束，重复绑定幂等放行）
        userRepository.bindSocialAccount(userId, platform, openId);
    }

    @Override
    public UserEntity userInfo(String userId) {
        UserAggregate user = userRepository.queryByUserId(userId);
        if (user == null) {
            throw new AppException(ResponseCode.AUTH_TOKEN_INVALID.getCode(), ResponseCode.AUTH_TOKEN_INVALID.getInfo());
        }
        return UserEntity.builder()
                .userId(user.getUserId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .phone(maskPhone(user.getPhone()))
                .status(user.getStatus())
                .build();
    }

    @Override
    public AuthTokenEntity issueToken(UserAggregate user) {
        return tokenService.issueToken(user);
    }

    @Override
    public AuthTokenEntity refreshToken(String refreshToken) {
        return tokenService.refreshToken(refreshToken);
    }

    @Override
    public void logout(String accessToken) {
        tokenService.logout(accessToken);
    }

    @Override
    public String validateAccessToken(String accessToken) {
        return tokenService.validateAccessToken(accessToken);
    }

    // ---------------- 内部支撑 ----------------

    /**
     * 12 位随机业务用户ID（数字字母）
     */
    private String generateUserId() {
        String chars = "0123456789abcdefghijklmnopqrstuvwxyz";
        StringBuilder sb = new StringBuilder(USER_ID_LENGTH);
        for (int i = 0; i < USER_ID_LENGTH; i++) {
            sb.append(chars.charAt(secureRandom.nextInt(chars.length())));
        }
        return sb.toString();
    }

    /**
     * 手机号脱敏：138****8000
     */
    private String maskPhone(String phone) {
        if (StringUtils.isBlank(phone) || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

}
