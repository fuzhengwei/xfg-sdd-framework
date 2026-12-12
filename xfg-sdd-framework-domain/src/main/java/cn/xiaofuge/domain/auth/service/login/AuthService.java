package cn.xiaofuge.domain.auth.service.login;

import cn.xiaofuge.domain.auth.adapter.port.ISmsSendPort;
import cn.xiaofuge.domain.auth.adapter.port.ISocialAuthPort;
import cn.xiaofuge.domain.auth.adapter.port.IWechatPortalPort;
import cn.xiaofuge.domain.auth.adapter.repository.IAuthTokenRepository;
import cn.xiaofuge.domain.auth.adapter.repository.IUserRepository;
import cn.xiaofuge.domain.auth.model.aggregate.UserAggregate;
import cn.xiaofuge.domain.auth.model.entity.AuthTokenEntity;
import cn.xiaofuge.domain.auth.model.entity.LoginCommandEntity;
import cn.xiaofuge.domain.auth.model.entity.LoginTicketEntity;
import cn.xiaofuge.domain.auth.model.entity.QrLoginTicketEntity;
import cn.xiaofuge.domain.auth.model.entity.RegisterCommandEntity;
import cn.xiaofuge.domain.auth.model.entity.UserEntity;
import cn.xiaofuge.domain.auth.model.valobj.LoginTypeEnumVO;
import cn.xiaofuge.domain.auth.model.valobj.UserStatusEnumVO;
import cn.xiaofuge.domain.auth.service.IAuthService;
import cn.xiaofuge.domain.auth.service.login.factory.LoginStrategyFactory;
import cn.xiaofuge.domain.auth.service.token.TokenService;
import cn.xiaofuge.domain.mail.adapter.port.IMailSendPort;
import cn.xiaofuge.domain.mail.model.entity.MailMessageEntity;
import cn.xiaofuge.domain.mail.model.vo.MailSceneEnumVO;
import cn.xiaofuge.domain.mail.service.IMailTemplateService;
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

    /** 邮箱验证码有效期（秒，与短信对齐） */
    private static final long EMAIL_CODE_EXPIRE_SECONDS = 300;

    /** 邮箱格式（宽松校验：本地段@域名） */
    private static final String EMAIL_PATTERN = "^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$";

    /** 短信发送频控窗口（秒） */
    private static final long SMS_SEND_LIMIT_SECONDS = 60;

    /** 扫码登录票据有效期（秒，与带参二维码有效期对齐） */
    private static final long QR_TICKET_EXPIRE_SECONDS = 300;

    /** 开放平台登录票据有效期（秒；一次性消费，短时效防泄露重放） */
    private static final long LOGIN_TICKET_EXPIRE_SECONDS = 120;

    /** 公众号社交平台标识（扫码确认绑定的 user_social_binding 平台键） */
    private static final String SOCIAL_PLATFORM_WECHAT_MP = "social_wechat_mp";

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
    private IWechatPortalPort wechatPortalPort;

    @Resource
    private TokenService tokenService;

    @Resource
    private IMailTemplateService mailTemplateService;

    @Resource
    private IMailSendPort mailSendPort;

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
        // 账号格式校验：仅限字母/数字/下划线/点/连字符（3-32 位），避免中文等作账号与昵称混淆
        if (!command.getUsername().matches("^[A-Za-z0-9_.-]{3,32}$")) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "账号仅限字母、数字、下划线、点、连字符（3-32 位）");
        }

        // 2. 用户名唯一校验
        if (userRepository.queryByUsername(command.getUsername()) != null) {
            throw new AppException(ResponseCode.AUTH_USER_EXIST.getCode(), ResponseCode.AUTH_USER_EXIST.getInfo());
        }

        // 3. 邮箱绑定（可选但成对：提供邮箱则必须携带验证码并通过校验）
        String email = null;
        if (StringUtils.isNotBlank(command.getEmail())) {
            email = command.getEmail().trim();
            if (StringUtils.isBlank(command.getEmailCode())) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "已填写邮箱，请同时提供邮箱验证码");
            }
            if (userRepository.queryByEmail(email) != null) {
                throw new AppException(ResponseCode.AUTH_EMAIL_EXIST.getCode(), ResponseCode.AUTH_EMAIL_EXIST.getInfo());
            }
            verifyEmailCode(email, command.getEmailCode());
        }

        // 4. BCrypt 加密 + 创建
        UserAggregate user = UserAggregate.builder()
                .userId(generateUserId())
                .username(command.getUsername())
                .password(passwordEncoder.encode(command.getPassword()))
                .nickname(StringUtils.defaultIfBlank(command.getNickname(), command.getUsername()))
                .phone(StringUtils.trimToNull(command.getPhone()))
                .email(email)
                .status(UserStatusEnumVO.NORMAL)
                .build();
        String userId = userRepository.createUser(user);
        log.info("用户注册完成. userId={} username={} email={}", userId, command.getUsername(), email);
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
    public void sendEmailCode(String email) {
        if (StringUtils.isBlank(email) || !email.trim().matches(EMAIL_PATTERN)) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "邮箱格式不正确");
        }
        String box = email.trim();
        // 60 秒频控（与短信同构，Redis setNx 抢占）
        if (!authTokenRepository.tryAcquireEmailSendLimit(box)) {
            throw new AppException(ResponseCode.AUTH_EMAIL_SEND_LIMIT.getCode(), ResponseCode.AUTH_EMAIL_SEND_LIMIT.getInfo());
        }
        // 6 位数字验证码，Redis 5 分钟有效；发送经标准邮件模板（EMAIL_CODE 场景）+ 邮件网关
        String code = String.format("%06d", secureRandom.nextInt(1_000_000));
        authTokenRepository.saveEmailCode(box, code, EMAIL_CODE_EXPIRE_SECONDS);
        MailMessageEntity message = mailTemplateService.render(
                MailSceneEnumVO.EMAIL_CODE,
                "邮箱验证码（5 分钟内有效）",
                "邮箱验证码",
                "您正在绑定/变更收件邮箱。请使用以下验证码完成校验：\n\n" + code
                        + "\n\n验证码 5 分钟内有效，请勿泄露给他人。",
                java.util.Map.of("有效期", "5 分钟", "用途", "收件邮箱绑定校验"),
                null, null);
        mailSendPort.send(box, message.getSubject(), message.getHtml());
        log.info("邮箱验证码发送完成. email={}", box);
    }

    @Override
    public void verifyEmailCode(String email, String code) {
        if (StringUtils.isBlank(email) || StringUtils.isBlank(code)) {
            throw new AppException(ResponseCode.AUTH_EMAIL_CODE_ERROR.getCode(), ResponseCode.AUTH_EMAIL_CODE_ERROR.getInfo());
        }
        String box = email.trim();
        String saved = authTokenRepository.queryEmailCode(box);
        // 一次性消费：无论比对成败都删除（防重放/防爆破重试同一码）
        authTokenRepository.removeEmailCode(box);
        if (saved == null || !saved.equals(code.trim())) {
            throw new AppException(ResponseCode.AUTH_EMAIL_CODE_ERROR.getCode(), ResponseCode.AUTH_EMAIL_CODE_ERROR.getInfo());
        }
        log.info("邮箱验证码校验通过. email={}", box);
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
    public void bindEmail(String userId, String email, String code) {
        // 1. 参数完备性（userId 由登录态 AuthContext 下发，不可伪造）
        if (StringUtils.isBlank(userId) || StringUtils.isBlank(email) || StringUtils.isBlank(code)) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "邮箱绑定参数为空");
        }
        String box = email.trim();
        if (!box.matches(EMAIL_PATTERN)) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "邮箱格式不正确");
        }

        // 2. 邮箱占用校验（被其他账号绑定则拒绝；本人已绑同邮箱则幂等放行）
        UserAggregate exist = userRepository.queryByEmail(box);
        UserAggregate self = userRepository.queryByUserId(userId);
        if (exist != null && !exist.getUserId().equals(userId)) {
            throw new AppException(ResponseCode.AUTH_EMAIL_EXIST.getCode(), ResponseCode.AUTH_EMAIL_EXIST.getInfo());
        }
        if (self != null && box.equals(self.getEmail())) {
            log.info("邮箱绑定幂等放行. userId={} email={}", userId, box);
            return;
        }

        // 3. 验证码校验（一次性消费）+ 落库
        verifyEmailCode(box, code);
        userRepository.updateEmail(userId, box);
        log.info("邮箱绑定完成. userId={} email={}", userId, box);
    }

    @Override
    public QrLoginTicketEntity createQrLoginTicket() {
        // 1. 票据生成 + 状态机初始化（WAITING 待确认，与二维码有效期对齐）
        String ticket = java.util.UUID.randomUUID().toString().replace("-", "");
        authTokenRepository.saveQrTicket(ticket, "WAITING", QR_TICKET_EXPIRE_SECONDS);

        // 2. 公众号带参临时二维码（scene 即 ticket，扫码事件回推确认）
        String qrUrl = wechatPortalPort.createTempQrCode(ticket, (int) QR_TICKET_EXPIRE_SECONDS);
        log.info("扫码登录二维码创建. ticket={} qrUrl={}", ticket, qrUrl);
        return QrLoginTicketEntity.builder().ticket(ticket).qrUrl(qrUrl).build();
    }

    @Override
    public LoginTicketEntity provisionLoginTicket(String username, String nickname, String avatar) {
        // 1. 参数完备性
        if (StringUtils.isBlank(username)) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "登录名为空");
        }

        // 2. 预置成员账号：已存在则复用（幂等），不存在自动注册（票据登录无密码凭据，密码随机）
        UserAggregate user = userRepository.queryByUsername(username);
        boolean created = false;
        if (user == null) {
            user = UserAggregate.builder()
                    .userId(generateUserId())
                    .username(username)
                    .password(passwordEncoder.encode(java.util.UUID.randomUUID().toString()))
                    .nickname(StringUtils.defaultIfBlank(nickname, username))
                    .avatar(StringUtils.trimToNull(avatar))
                    .status(UserStatusEnumVO.NORMAL)
                    .build();
            userRepository.createUser(user);
            created = true;
            log.info("开放平台预置成员注册完成. username={} userId={}", username, user.getUserId());
        }

        // 3. 换发一次性登录票据（短期有效，读取即删除）
        String ticket = java.util.UUID.randomUUID().toString().replace("-", "");
        authTokenRepository.saveLoginTicket(ticket, user.getUserId(), LOGIN_TICKET_EXPIRE_SECONDS);
        log.info("开放平台登录票据签发. username={} userId={} ticket={}", username, user.getUserId(), ticket);
        return LoginTicketEntity.builder()
                .ticket(ticket)
                .userId(user.getUserId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .created(created)
                .build();
    }

    @Override
    public void confirmQrScan(String sceneStr, String openId) {
        if (StringUtils.isBlank(sceneStr) || StringUtils.isBlank(openId)) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "扫码确认参数为空");
        }

        // 1. 票据有效性前置检查（过期静默忽略，扫码事件无需回执错误）
        if (StringUtils.isBlank(authTokenRepository.queryQrTicket(sceneStr))) {
            log.info("扫码确认票据过期，忽略. ticket={} openId={}", sceneStr, openId);
            return;
        }

        // 2. openId 定位用户（social_wechat_mp 绑定关系）；未绑定自动注册（扫码即登录）
        UserAggregate user = userRepository.queryBySocialOpenId(SOCIAL_PLATFORM_WECHAT_MP, openId);
        if (user == null) {
            log.info("扫码用户首次登录，自动注册. openId={}", openId);
            // 用户名取 openId 摘要保证唯一；密码随机（扫码登录无密码凭据，可后续改密）
            String username = "wx_" + sha1Hex(openId).substring(0, 12);
            UserAggregate created = UserAggregate.builder()
                    .userId(generateUserId())
                    .username(username)
                    .password(passwordEncoder.encode(java.util.UUID.randomUUID().toString()))
                    .nickname("微信用户_" + StringUtils.right(openId, 4))
                    .status(UserStatusEnumVO.NORMAL)
                    .build();
            userRepository.createUser(created);
            userRepository.bindSocialAccount(created.getUserId(), SOCIAL_PLATFORM_WECHAT_MP, openId);
            user = created;
            log.info("扫码用户注册并绑定完成. userId={} username={}", created.getUserId(), username);
        }

        // 3. 票据确认：PC 轮询 loginType=qrcode 读到 userId 即签发令牌
        authTokenRepository.confirmQrTicket(sceneStr, user.getUserId());
        log.info("扫码确认完成. ticket={} userId={}", sceneStr, user.getUserId());
    }

    private UserAggregate loadUser(String userId) {
        UserAggregate user = userRepository.queryByUserId(userId);
        if (user == null) {
            throw new AppException(ResponseCode.AUTH_USER_NOT_EXIST.getCode(), ResponseCode.AUTH_USER_NOT_EXIST.getInfo());
        }
        return user;
    }

    /** openId 摘要（用户名唯一后缀） */    private String sha1Hex(String value) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-1");
            byte[] bytes = digest.digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-1 摘要异常", e);
        }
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
                .avatar(user.getAvatar())
                .bio(user.getBio())
                .phone(maskPhone(user.getPhone()))
                .email(maskEmail(user.getEmail()))
                .platformLogin(user.getPlatformLogin())
                .status(user.getStatus())
                .build();
    }

    @Override
    public UserEntity updateProfile(String userId, String nickname, String bio) {
        return updateProfile(userId, nickname, bio, null);
    }

    @Override
    public UserEntity updateProfile(String userId, String nickname, String bio, String avatar) {
        String trimmedName = null == nickname ? null : nickname.trim();
        String trimmedBio = null == bio ? null : bio.trim();
        if (null == trimmedName || trimmedName.isEmpty()) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "昵称不能为空");
        }
        if (trimmedName.length() > 32) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "昵称最长 32 字");
        }
        if (null != trimmedBio && trimmedBio.length() > 255) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "简介最长 255 字");
        }
        userRepository.updateProfile(userId, trimmedName, trimmedBio);
        // 可选头像：前端压缩后的 base64 dataURL（约 ≤110KB 图片）或社交平台 URL
        if (null != avatar && !avatar.isBlank()) {
            String trimmedAvatar = avatar.trim();
            if (!trimmedAvatar.matches("^data:image/(png|jpeg|jpg|webp|gif);base64,[A-Za-z0-9+/=]+$")
                    && !trimmedAvatar.matches("^https?://.+$")) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "头像格式不正确");
            }
            if (trimmedAvatar.length() > 150_000) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "头像过大，请压缩后上传");
            }
            userRepository.updateAvatar(userId, trimmedAvatar);
        }
        return userInfo(userId);
    }

    @Override
    public java.util.List<String> socialPlatforms(String userId) {
        return userRepository.querySocialPlatforms(userId);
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

    /**
     * 邮箱脱敏：ab****@gmail.com（本地段保留前 2 字符，域名可见）
     */
    private String maskEmail(String email) {
        if (StringUtils.isBlank(email) || !email.contains("@")) {
            return email;
        }
        int at = email.indexOf('@');
        String local = email.substring(0, at);
        if (local.length() <= 2) {
            return "**" + email.substring(at);
        }
        return local.substring(0, 2) + "****" + email.substring(at);
    }

}
