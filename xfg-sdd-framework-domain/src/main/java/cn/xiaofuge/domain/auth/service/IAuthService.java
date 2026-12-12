package cn.xiaofuge.domain.auth.service;

import cn.xiaofuge.domain.auth.model.aggregate.UserAggregate;
import cn.xiaofuge.domain.auth.model.entity.AuthTokenEntity;
import cn.xiaofuge.domain.auth.model.entity.LoginCommandEntity;
import cn.xiaofuge.domain.auth.model.entity.QrLoginTicketEntity;
import cn.xiaofuge.domain.auth.model.entity.LoginTicketEntity;
import cn.xiaofuge.domain.auth.model.entity.RegisterCommandEntity;
import cn.xiaofuge.domain.auth.model.entity.UserEntity;

/**
 * 认证领域服务接口
 * <p>
 * 轻量能力（注册/发码/用户信息）由 trigger 直接调用；登录主流程
 * 由 case 层 wrench 策略树编排，仅经由本接口的 verifyIdentity 进入策略路由。
 */
public interface IAuthService {

    /**
     * 身份校验（统一登录入口）：按 loginType 路由登录策略，校验凭据
     *
     * @return 用户聚合
     */
    UserAggregate verifyIdentity(LoginCommandEntity command);

    /**
     * 注册用户（用户名唯一校验 + BCrypt 加密 + 创建）
     *
     * @return 业务用户ID
     */
    String register(RegisterCommandEntity command);

    /**
     * 发送短信验证码（60s 频控，验证码 Redis 5 分钟有效）
     */
    void sendSmsCode(String phone);

    /**
     * 发送邮箱验证码（标准邮件模板 EMAIL_CODE 场景；60s 频控，验证码 Redis 5 分钟有效）
     */
    void sendEmailCode(String email);

    /**
     * 校验邮箱验证码（一次性消费：比对后即删，防重放）
     *
     * @param email 邮箱
     * @param code  用户提交的验证码
     */
    void verifyEmailCode(String email, String code);

    /**
     * 查询用户安全视图（剥离凭据）
     */
    UserEntity userInfo(String userId);

    /**
     * 更新用户资料（昵称 + 个人简介，均支持表情）
     */
    UserEntity updateProfile(String userId, String nickname, String bio);

    /**
     * 更新个人资料（含可选头像：前端压缩后的 base64 dataURL，或社交平台 URL）
     */
    UserEntity updateProfile(String userId, String nickname, String bio, String avatar);

    /**
     * 查询用户已绑定的社交平台列表（如 social_github）
     */
    java.util.List<String> socialPlatforms(String userId);

    /**
     * 签发双令牌（校验凭据通过后调用）
     */
    AuthTokenEntity issueToken(UserAggregate user);

    /**
     * 构建社交授权跳转地址（开放平台扫码 / 公众号网页授权需先引导用户授权）
     *
     * @param platform    社交平台标识（social_wechat_open / social_wechat_mp）
     * @param redirectUri 授权完成后的回调地址
     * @return 授权跳转地址；平台未配置返回 null
     */
    String buildSocialAuthorizeUrl(String platform, String redirectUri);

    /**
     * 绑定社交账号（登录态）：授权码换 openId 后建立 user_social_binding 绑定关系，
     * platform + open_id 唯一约束幂等（重复绑定放行）。
     *
     * @param userId     当前登录用户（AuthContext 下发，不可由请求参数伪造）
     * @param platform   社交平台标识（social_wechat_open / social_wechat_mp 等）
     * @param socialCode 社交授权码（mock 环境约定 mock:{openId}）
     */
    void bindSocial(String userId, String platform, String socialCode);

    /**
     * 绑定/换绑邮箱（登录态）：先校验邮箱验证码，再落库。
     * 已有邮箱则为换绑（同样需验证码），邮箱被其他账号占用则拒绝。
     *
     * @param userId 当前登录用户（AuthContext 下发）
     * @param email  邮箱
     * @param code   邮箱验证码
     */
    void bindEmail(String userId, String email, String code);

    /**
     * 创建扫码登录二维码（票据写入 Redis 状态机 WAITING，5 分钟有效；
     * 经公众号带参二维码能力生成 scene=ticket 的临时二维码）
     *
     * @return 票据 + 二维码链接（PC 前端渲染二维码，凭 ticket 轮询登录）
     */
    QrLoginTicketEntity createQrLoginTicket();

    /**
     * 开放平台联合登录：为外部应用（如 dsh-java 项目空间）预置成员账号并换发一次性登录票据
     * <p>
     * 用户名已存在则复用（幂等）；不存在则自动注册（密码随机，票据登录无密码凭据）。
     * 票据短期有效、一次性消费，前端凭 ticket 以 loginType=ticket 调统一登录接口换取令牌。
     *
     * @param username 登录名（外部应用的成员唯一标识，预置账号键）
     * @param nickname 昵称（可空，缺省用登录名）
     * @param avatar   头像 URL（可空）
     * @return 票据 + 用户信息（created 标记本次是否新建账号）
     */
    LoginTicketEntity provisionLoginTicket(String username, String nickname, String avatar);

    /**
     * 扫码确认（微信门户事件回调）：scene 票据 → 确认用户写入票据状态机
     * <p>
     * openId 已绑定（social_wechat_mp）直接确认；未绑定自动注册并建立绑定
     * （扫码即登录，测试号联调无绑定引导页）；票据过期静默忽略。
     *
     * @param sceneStr 场景值（扫码登录票据）
     * @param openId   扫码用户公众号 openId
     */
    void confirmQrScan(String sceneStr, String openId);

    /**
     * 刷新令牌（旋转续期：旧 refresh 作废，签发新令牌对）
     */
    AuthTokenEntity refreshToken(String refreshToken);

    /**
     * 登出（删除当前访问令牌登录态与刷新令牌白名单）
     */
    void logout(String accessToken);

    /**
     * 校验访问令牌（拦截器调用）：验签 + 过期 + Redis 登录态
     *
     * @return 业务用户ID；无效抛 AppException（TOKEN_EXPIRED / TOKEN_INVALID）
     */
    String validateAccessToken(String accessToken);

}
