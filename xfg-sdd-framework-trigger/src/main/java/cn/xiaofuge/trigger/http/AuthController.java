package cn.xiaofuge.trigger.http;

import cn.xiaofuge.api.dto.AuthEmailBindRequestDTO;
import cn.xiaofuge.api.dto.AuthLoginRequestDTO;
import cn.xiaofuge.api.dto.AuthLoginResponseDTO;
import cn.xiaofuge.api.dto.AuthOpenTicketRequestDTO;
import cn.xiaofuge.api.dto.AuthQrCodeResponseDTO;
import cn.xiaofuge.api.dto.AuthRegisterRequestDTO;
import cn.xiaofuge.api.dto.AuthRefreshTokenRequestDTO;
import cn.xiaofuge.api.dto.AuthSocialAuthorizeUrlResponseDTO;
import cn.xiaofuge.api.dto.AuthSocialBindRequestDTO;
import cn.xiaofuge.api.dto.AuthUserInfoResponseDTO;
import cn.xiaofuge.api.response.Response;
import cn.xiaofuge.cases.IAuthLoginCaseService;
import cn.xiaofuge.domain.auth.model.entity.AuthTokenEntity;
import cn.xiaofuge.domain.auth.model.entity.LoginCommandEntity;
import cn.xiaofuge.domain.auth.model.entity.LoginTicketEntity;
import cn.xiaofuge.domain.auth.model.entity.QrLoginTicketEntity;
import cn.xiaofuge.domain.auth.model.entity.RegisterCommandEntity;
import cn.xiaofuge.domain.auth.model.entity.UserEntity;
import cn.xiaofuge.domain.auth.service.IAuthService;
import cn.xiaofuge.types.common.AuthContext;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * 认证登录入站适配器
 * <p>
 * 职责：DTO 校验与转换 → 轻量能力直调 Domain（注册/发码/刷新/登出/用户信息）、
 * 登录主流程调 Case 层（wrench 策略树）→ 包装 Response；不做任何业务逻辑。
 */
@Slf4j
@RestController
@CrossOrigin
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final String AUTH_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    /** 社交授权回调 302 落地前端页（携带 platform/socialCode 由前端完成登录） */
    @Value("${auth.social.callback-frontend-url:http://localhost:8091/web/qrshop/index.html}")
    private String socialCallbackFrontendUrl;

    /**
     * state 路由白名单：前端发起授权时在 authorizeUrl 附加 state=页面标识，
     * 回调 302 优先按 state 相对路径落地对应前端页（天然适配内网穿透域名）；
     * 未携带/不在白名单时回落 auth.social.callback-frontend-url 配置。
     */
    private static final Set<String> SOCIAL_FRONTEND_PAGES = Set.of("vshop", "qrshop", "im");

    /** 已开启的登录方式（auth.login.enabled-methods，逗号分隔 loginType；前端按此动态渲染登录 Tab） */
    @Value("${auth.login.enabled-methods:password,sms,qrcode,social_github}")
    private List<String> enabledLoginMethods;

    /** 开放平台联合登录应用凭证（auth.open.app-token；为空则开放接口拒绝调用，安全默认关闭） */
    @Value("${auth.open.app-token:}")
    private String openAppToken;

    @Resource
    private IAuthLoginCaseService authLoginCaseService;

    @Resource
    private IAuthService authService;

    /**
     * 注册（账号密码 + 可选邮箱验证码绑定）
     * <p>
     * 推荐带邮箱注册：先 POST /email/send-code 获取验证码，再携 email+emailCode 注册，
     * 注册即绑定邮箱，可后续邮箱验证码登录。
     * 调试：{"username":"xiaofuge","password":"123456","nickname":"小傅哥","email":"a@b.com","emailCode":"123456"}
     */
    @PostMapping("/register")
    public Response<String> register(@RequestBody AuthRegisterRequestDTO requestDTO, HttpServletRequest request) {
        try {
            log.info("用户注册. username={} email={}", requestDTO.getUsername(), requestDTO.getEmail());

            RegisterCommandEntity command = RegisterCommandEntity.builder()
                    .username(requestDTO.getUsername())
                    .password(requestDTO.getPassword())
                    .nickname(requestDTO.getNickname())
                    .phone(requestDTO.getPhone())
                    .email(requestDTO.getEmail())
                    .emailCode(requestDTO.getEmailCode())
                    .ip(clientIp(request))
                    .build();
            String userId = authService.register(command);

            return Response.<String>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(userId)
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 统一登录入口（loginType 路由：password / sms / social_wechat / social_wechat_open / social_wechat_mp / qrcode）
     * <p>
     * 调试：{"loginType":"password","username":"xiaofuge","password":"123456"}
     */
    @PostMapping("/login")
    public Response<AuthLoginResponseDTO> login(@RequestBody AuthLoginRequestDTO requestDTO, HttpServletRequest request) {
        try {
            log.info("用户登录. loginType={}", requestDTO.getLoginType());

            LoginCommandEntity command = buildLoginCommand(requestDTO, request);
            AuthTokenEntity authToken = authLoginCaseService.login(command);

            return Response.<AuthLoginResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(toLoginResponse(authToken))
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 开放平台联合登录：预置成员账号并换发一次性登录票据（外部应用专用，X-App-Token 鉴权）
     * <p>
     * 场景：外部应用（如 dsh-java 项目空间）持应用凭证为本项目成员开通 IM 账号，
     * 前端拿 ticket 以 loginType=ticket 调统一登录接口静默换令牌（票据 120 秒有效、读取即焚）。
     * 调试：POST /api/v1/auth/open/login-ticket -H "X-App-Token: xxx"
     *      {"username":"dsh_member_1","nickname":"成员一"}
     */
    @PostMapping("/open/login-ticket")
    public Response<AuthOpenTicketRequestDTO.ProvisionResponseDTO> provisionLoginTicket(
            @RequestBody AuthOpenTicketRequestDTO requestDTO,
            @RequestHeader(value = "X-App-Token", required = false) String appToken) {
        try {
            if (StringUtils.isBlank(openAppToken)) {
                throw new AppException(ResponseCode.AUTH_TOKEN_INVALID.getCode(), "开放接口未启用");
            }
            if (!openAppToken.equals(appToken)) {
                log.warn("开放接口凭证校验失败. uri=/api/v1/auth/open/login-ticket");
                throw new AppException(ResponseCode.AUTH_TOKEN_INVALID.getCode(), "应用凭证无效");
            }
            LoginTicketEntity result = authService.provisionLoginTicket(
                    requestDTO.getUsername(), requestDTO.getNickname(), requestDTO.getAvatar());
            return Response.<AuthOpenTicketRequestDTO.ProvisionResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(AuthOpenTicketRequestDTO.ProvisionResponseDTO.builder()
                            .ticket(result.getTicket())
                            .userId(result.getUserId())
                            .username(result.getUsername())
                            .nickname(result.getNickname())
                            .created(result.getCreated())
                            .build())
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 扫码登录取二维码（匿名可访问）
     * <p>
     * PC 端先取二维码（ticket + qrUrl，前端渲染二维码图片），手机微信扫码确认后
     * （公众号事件推送 → 票据状态机流转 userId），凭 ticket 以 loginType=qrcode
     * 调统一登录接口完成登录。
     * 调试：GET /api/v1/auth/qrcode → POST /api/v1/auth/login {"loginType":"qrcode","qrTicket":"..."}
     */
    @GetMapping("/qrcode")
    public Response<AuthQrCodeResponseDTO> qrCode() {
        try {
            QrLoginTicketEntity ticketEntity = authService.createQrLoginTicket();

            return Response.<AuthQrCodeResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(AuthQrCodeResponseDTO.builder()
                            .ticket(ticketEntity.getTicket())
                            .qrUrl(ticketEntity.getQrUrl())
                            .build())
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 社交授权跳转地址（匿名可访问）
     * <p>
     * 开放平台扫码 / 公众号网页授权场景先取授权 URL 引导用户；
     * 授权完成回调携带授权码后，走统一登录接口完成登录。
     * 调试：GET /api/v1/auth/social-auth-url?platform=social_wechat_open&redirectUri=https://example.com/callback
     */
    @GetMapping("/social-auth-url")
    public Response<AuthSocialAuthorizeUrlResponseDTO> socialAuthUrl(@RequestParam("platform") String platform,
                                                                     @RequestParam(value = "redirectUri", required = false) String redirectUri) {
        try {
            log.info("获取社交授权地址. platform={} redirectUri={}", platform, redirectUri);
            String authorizeUrl = authService.buildSocialAuthorizeUrl(platform, redirectUri);

            return Response.<AuthSocialAuthorizeUrlResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(AuthSocialAuthorizeUrlResponseDTO.builder()
                            .authorizeUrl(authorizeUrl)
                            .build())
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 查询已开启的登录方式（配置驱动：auth.login.enabled-methods）
     * <p>
     * 前端按返回动态渲染登录方式 Tab，实现「配置开了哪些、页面就展示哪些」。
     * 免登录白名单（登录前置信息）。
     * 调试：GET /api/v1/auth/methods
     */
    @GetMapping("/methods")
    public Response<List<String>> loginMethods() {
        return Response.<List<String>>builder()
                .code(ResponseCode.SUCCESS.getCode())
                .info(ResponseCode.SUCCESS.getInfo())
                .data(enabledLoginMethods.stream().map(String::trim).filter(StringUtils::isNotBlank).toList())
                .build();
    }

    /**
     * 社交授权回调统一承接（GitHub 等浏览器跳转授权平台）
     * <p>
     * GitHub OAuth App 的 Authorization callback URL 配置本接口（如
     * /api/v1/auth/callback/social_github），用户授权完成后浏览器携带
     * ?code= 落地本接口，302 重定向至前端页并携带 platform/socialCode，
     * 由前端调统一登录接口（loginType=social_github）换取令牌。
     * 免登录白名单（回调本身即凭证流转，无登录态）。
     * 调试：GET /api/v1/auth/callback/social_github?code=mock:gh123
     */
    @GetMapping("/callback/{platform}")
    public void socialCallback(@PathVariable("platform") String platform,
                               @RequestParam(value = "code", required = false) String code,
                               @RequestParam(value = "state", required = false) String state,
                               HttpServletResponse response) throws IOException {
        String target;
        UriComponentsBuilder targetBuilder = StringUtils.isNotBlank(state) && SOCIAL_FRONTEND_PAGES.contains(state)
                ? UriComponentsBuilder.fromUriString("/web/" + state + "/index.html")
                : UriComponentsBuilder.fromUriString(socialCallbackFrontendUrl);
        target = targetBuilder
                .queryParam("platform", platform)
                .queryParamIfPresent("socialCode", Optional.ofNullable(StringUtils.trimToNull(code)))
                .build().toUriString();
        log.info("社交授权回调承接. platform={} state={} -> {}", platform, state, target);
        response.sendRedirect(target);
    }

    /**
     * 发送短信验证码
     * <p>
     * 调试：{"phone":"13800008000"}；Mock 渠道验证码打日志
     */
    @PostMapping("/sms/send-code")
    public Response<Boolean> sendSmsCode(@RequestBody AuthLoginRequestDTO requestDTO) {
        try {
            log.info("发送短信验证码. phone={}", requestDTO.getPhone());
            authService.sendSmsCode(requestDTO.getPhone());

            return Response.<Boolean>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(true)
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 发送邮箱验证码（地址邮箱绑定/变更校验；登录态内操作）
     * <p>
     * 调试：{"email":"user@example.com"}；Mock 渠道验证码打日志
     */
    @PostMapping("/email/send-code")
    public Response<Boolean> sendEmailCode(@RequestBody AuthLoginRequestDTO requestDTO) {
        try {
            log.info("发送邮箱验证码. email={}", requestDTO.getEmail());
            authService.sendEmailCode(requestDTO.getEmail());

            return Response.<Boolean>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(true)
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 刷新令牌（旋转续期）
     */
    @PostMapping("/refresh-token")
    public Response<AuthLoginResponseDTO> refreshToken(@RequestBody AuthRefreshTokenRequestDTO requestDTO) {
        try {
            log.info("刷新令牌");
            AuthTokenEntity authToken = authService.refreshToken(requestDTO.getRefreshToken());

            return Response.<AuthLoginResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(toLoginResponse(authToken))
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 登出（需鉴权）
     */
    @PostMapping("/logout")
    public Response<Boolean> logout(@RequestHeader(value = AUTH_HEADER, required = false) String authorization) {
        try {
            String accessToken = extractToken(authorization);
            log.info("用户登出");
            authService.logout(accessToken);

            return Response.<Boolean>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(true)
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 当前登录用户信息（需鉴权）
     */
    @GetMapping("/user-info")
    public Response<AuthUserInfoResponseDTO> userInfo() {
        try {
            String userId = AuthContext.getUserId();
            log.info("查询用户信息. userId={}", userId);
            UserEntity user = authService.userInfo(userId);

            return Response.<AuthUserInfoResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(AuthUserInfoResponseDTO.builder()
                            .userId(user.getUserId())
                            .username(user.getUsername())
                            .nickname(user.getNickname())
                            .avatar(user.getAvatar())
                            .bio(user.getBio())
                            .phone(user.getPhone())
                            .email(user.getEmail())
                            .platformLogin(user.getPlatformLogin())
                            .status(user.getStatus() == null ? null : user.getStatus().getCode())
                            .build())
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 更新个人资料（昵称 + 个人简介，均支持表情；avatar 可选：前端压缩后的 base64 dataURL；需鉴权）
     * 调试：POST /api/v1/auth/profile {nickname, bio, avatar?}
     */
    @PostMapping("/profile")
    public Response<AuthUserInfoResponseDTO> updateProfile(@RequestBody Map<String, Object> body) {
        try {
            String userId = AuthContext.getUserId();
            String nickname = null == body.get("nickname") ? null : String.valueOf(body.get("nickname"));
            String bio = null == body.get("bio") ? null : String.valueOf(body.get("bio"));
            String avatar = null == body.get("avatar") ? null : String.valueOf(body.get("avatar"));
            UserEntity user = authService.updateProfile(userId, nickname, bio, avatar);
            log.info("更新个人资料. userId={}", userId);
            return Response.<AuthUserInfoResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(AuthUserInfoResponseDTO.builder()
                            .userId(user.getUserId())
                            .username(user.getUsername())
                            .nickname(user.getNickname())
                            .avatar(user.getAvatar())
                            .bio(user.getBio())
                            .phone(user.getPhone())
                            .email(user.getEmail())
                            .platformLogin(user.getPlatformLogin())
                            .status(user.getStatus() == null ? null : user.getStatus().getCode())
                            .build())
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 查询当前登录用户已绑定的社交平台列表（如 ["social_github"]；需鉴权）
     * 调试：GET /api/v1/auth/social/bindings
     */
    @GetMapping("/social/bindings")
    public Response<java.util.List<String>> socialBindings() {
        try {
            String userId = AuthContext.getUserId();
            return Response.<java.util.List<String>>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(authService.socialPlatforms(userId))
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 绑定社交账号（需鉴权，登录态 userId 为绑定主体）
     * <p>
     * 调试：POST /api/v1/auth/social/bind {"platform":"social_wechat_open","socialCode":"mock:openId123"}
     */
    @PostMapping("/social/bind")
    public Response<Boolean> socialBind(@RequestBody AuthSocialBindRequestDTO requestDTO) {
        try {
            String userId = AuthContext.getUserId();
            log.info("绑定社交账号. userId={} platform={}", userId, requestDTO.getPlatform());
            authService.bindSocial(userId, requestDTO.getPlatform(), requestDTO.getSocialCode());
            return Response.<Boolean>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(Boolean.TRUE)
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 绑定/换绑邮箱（需鉴权，登录态 userId 为绑定主体）
     * <p>
     * 面向 GitHub 等社交联合登录的账号（无密码凭据）补绑邮箱，也支持密码账号换绑；
     * 同一邮箱重复绑定幂等放行。先 POST /email/send-code 获取验证码。
     * 调试：POST /api/v1/auth/email/bind {"email":"a@b.com","emailCode":"123456"}
     */
    @PostMapping("/email/bind")
    public Response<Boolean> emailBind(@RequestBody AuthEmailBindRequestDTO requestDTO) {
        try {
            String userId = AuthContext.getUserId();
            if (StringUtils.isNotBlank(AuthContext.getBotId())) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "Bot 账号不支持绑定邮箱");
            }
            log.info("绑定邮箱. userId={} email={}", userId, requestDTO.getEmail());
            authService.bindEmail(userId, requestDTO.getEmail(), requestDTO.getEmailCode());
            return Response.<Boolean>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(Boolean.TRUE)
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    // ---------------- 内部支撑 ----------------

    private LoginCommandEntity buildLoginCommand(AuthLoginRequestDTO requestDTO, HttpServletRequest request) {
        return LoginCommandEntity.builder()
                .loginType(requestDTO.getLoginType())
                .username(requestDTO.getUsername())
                .password(requestDTO.getPassword())
                .phone(requestDTO.getPhone())
                .email(requestDTO.getEmail())
                .emailCode(requestDTO.getEmailCode())
                .smsCode(requestDTO.getSmsCode())
                .socialCode(requestDTO.getSocialCode())
                .qrTicket(requestDTO.getQrTicket())
                .ticket(requestDTO.getTicket())
                .ip(clientIp(request))
                .build();
    }

    private AuthLoginResponseDTO toLoginResponse(AuthTokenEntity authToken) {
        // expiresInMinutes 按实际签发的 accessToken 过期时间计算，避免与配置漂移
        long expiresInMinutes = Math.max(0,
                (authToken.getAccessTokenExpire().getTime() - System.currentTimeMillis()) / 60000L);
        return AuthLoginResponseDTO.builder()
                .accessToken(authToken.getAccessToken())
                .refreshToken(authToken.getRefreshToken())
                .expiresInMinutes((int) expiresInMinutes)
                .userId(authToken.getUserId())
                .username(authToken.getUsername())
                .nickname(authToken.getNickname())
                .build();
    }

    private String extractToken(String authorization) {
        if (StringUtils.isBlank(authorization) || !authorization.startsWith(BEARER_PREFIX)) {
            return null;
        }
        return authorization.substring(BEARER_PREFIX.length());
    }

    private String clientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        return StringUtils.isBlank(ip) ? request.getRemoteAddr() : StringUtils.split(ip, ",")[0].trim();
    }

    /**
     * AppException → 业务错误码；未知异常 → 0001 统一文案（不泄露内部细节）
     */
    private <T> Response<T> buildErrorResponse(Exception e) {
        if (e instanceof cn.xiaofuge.types.exception.AppException appException) {
            return Response.<T>builder()
                    .code(appException.getCode())
                    .info(appException.getInfo())
                    .build();
        }
        log.error("认证接口未知异常", e);
        return Response.<T>builder()
                .code(ResponseCode.UN_ERROR.getCode())
                .info(ResponseCode.UN_ERROR.getInfo())
                .build();
    }

}
