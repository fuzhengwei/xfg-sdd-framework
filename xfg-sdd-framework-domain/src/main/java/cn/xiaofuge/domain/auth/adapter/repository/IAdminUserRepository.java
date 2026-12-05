package cn.xiaofuge.domain.auth.adapter.repository;

import cn.xiaofuge.domain.auth.model.entity.AdminUserEntity;

/**
 * 管理后台账号仓储接口（domain 定义、infrastructure 实现）
 * <p>
 * 账号存 admin_user 表（MySQL），会话令牌存 Redis——由实现类统一编排。
 */
public interface IAdminUserRepository {

    /**
     * 按登录名查询管理账号
     *
     * @return 账号实体（含 BCrypt 密文）；不存在返回 null
     */
    AdminUserEntity queryByUsername(String username);

    /**
     * 保存管理会话令牌（登录成功后签发）
     *
     * @param token         不透明会话令牌
     * @param username      登录名
     * @param expireSeconds 有效期（秒）
     */
    void saveSession(String token, String username, long expireSeconds);

    /**
     * 按会话令牌查询登录名
     *
     * @return 登录名；会话无效/已过期返回 null
     */
    String queryUsernameBySession(String token);

    /**
     * 删除管理会话（登出）
     */
    void removeSession(String token);

    /**
     * 登录失败计数 +1（Redis incr，窗口与锁定时长同参）
     *
     * @param username    登录名
     * @param lockMinutes 计数窗口（分钟）
     * @return 当前累计失败次数
     */
    long incrLoginFailCount(String username, long lockMinutes);

    /**
     * 清零登录失败计数（登录成功后调用）
     */
    void clearLoginFailCount(String username);

    /**
     * 查询当前累计失败次数
     */
    long queryLoginFailCount(String username);

}
