package cn.xiaofuge.domain.auth.adapter.repository;

import cn.xiaofuge.domain.auth.model.aggregate.UserAggregate;

/**
 * 用户仓储接口（domain 定义、infrastructure 实现，缓存优先）
 */
public interface IUserRepository {

    /**
     * 按登录名查询用户聚合
     *
     * @return 用户聚合，不存在返回 null
     */
    UserAggregate queryByUsername(String username);

    /**
     * 按手机号查询用户聚合
     *
     * @return 用户聚合，不存在返回 null
     */
    UserAggregate queryByPhone(String phone);

    /**
     * 按邮箱查询用户聚合
     *
     * @return 用户聚合，不存在返回 null
     */
    UserAggregate queryByEmail(String email);

    /**
     * 按业务用户ID查询用户聚合
     *
     * @return 用户聚合，不存在返回 null
     */
    UserAggregate queryByUserId(String userId);

    /**
     * 按用户名/昵称模糊搜索用户（IM 加好友搜索用）
     *
     * @param keyword 关键字
     * @param limit   最大返回条数
     * @return 用户聚合列表（可能为空）
     */
    java.util.List<UserAggregate> searchByUsernameLike(String keyword, int limit);

    /**
     * 按社交平台唯一标识查询用户聚合
     *
     * @param platform 平台标识
     * @param openId   平台内唯一标识
     * @return 用户聚合，不存在或未绑定返回 null
     */
    UserAggregate queryBySocialOpenId(String platform, String openId);

    /**
     * 创建用户
     *
     * @param user 用户聚合（password 已 BCrypt 加密）
     * @return 业务用户ID
     */
    String createUser(UserAggregate user);

    /**
     * 绑定社交账号
     *
     * @param userId  业务用户ID
     * @param platform 平台标识
     * @param openId  平台内唯一标识
     */
    void bindSocialAccount(String userId, String platform, String openId);

    /**
     * 查询用户已绑定的社交平台列表（去重，如 social_github）
     */
    java.util.List<String> querySocialPlatforms(String userId);

    /**
     * 更新用户头像（社交登录时同步平台头像，如 GitHub avatar_url）
     *
     * @param userId 业务用户ID
     * @param avatar 头像地址
     */
    void updateAvatar(String userId, String avatar);

    /**
     * 同步社交平台 login 名（GitHub login，加好友搜索用）
     */
    void updatePlatformLogin(String userId, String platformLogin);

    /**
     * 更新用户资料（昵称 + 个人简介）
     */
    void updateProfile(String userId, String nickname, String bio);

    /**
     * 绑定/换绑邮箱（调用前须完成邮箱验证码校验）
     */
    void updateEmail(String userId, String email);

}
