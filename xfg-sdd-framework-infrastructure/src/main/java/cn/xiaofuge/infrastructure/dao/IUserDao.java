package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.UserPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户 DAO
 */
@Mapper
public interface IUserDao {

    /** 按用户名查询 */
    UserPO queryByUsername(String username);

    /** 按手机号查询 */
    UserPO queryByPhone(String phone);

    /** 按邮箱查询 */
    UserPO queryByEmail(String email);

    /** 按业务用户ID查询 */
    UserPO queryByUserId(String userId);

    /** 按用户名/昵称模糊搜索（IM 加好友搜索用，最多返回 limit 条） */
    java.util.List<UserPO> searchByUsernameLike(@org.apache.ibatis.annotations.Param("keyword") String keyword,
                                                @org.apache.ibatis.annotations.Param("limit") int limit);

    /** 新增用户 */
    void insert(UserPO userPO);

    /** 同步社交平台 login 名（每次社交登录对齐最新，供加好友搜索） */
    void updatePlatformLogin(@org.apache.ibatis.annotations.Param("userId") String userId,
                             @org.apache.ibatis.annotations.Param("platformLogin") String platformLogin);

    /** 更新用户资料（昵称 + 个人简介，IM 资料编辑用） */
    void updateProfile(@org.apache.ibatis.annotations.Param("userId") String userId,
                       @org.apache.ibatis.annotations.Param("nickname") String nickname,
                       @org.apache.ibatis.annotations.Param("bio") String bio);

    /** 更新用户头像（社交登录同步平台头像，如 GitHub avatar_url） */
    void updateAvatar(@org.apache.ibatis.annotations.Param("userId") String userId,
                      @org.apache.ibatis.annotations.Param("avatar") String avatar);

    /** 绑定/换绑邮箱（调用前须完成邮箱验证码校验） */
    void updateEmail(@org.apache.ibatis.annotations.Param("userId") String userId,
                     @org.apache.ibatis.annotations.Param("email") String email);

    /** 用户总数（管理侧经营统计） */
    long countUsers();

}
