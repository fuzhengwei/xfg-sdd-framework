package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.UserSocialBindingPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 社交账号绑定 DAO
 */
@Mapper
public interface IUserSocialBindingDao {

    /**
     * 按平台 + openId 查询绑定关系
     */
    UserSocialBindingPO queryByPlatformAndOpenId(@Param("platform") String platform, @Param("openId") String openId);

    /**
     * 查询用户已绑定的平台列表（去重）
     */
    java.util.List<String> queryPlatformsByUserId(@Param("userId") String userId);

    /**
     * 新增绑定关系（platform + open_id 唯一约束，重复插入抛 DuplicateKeyException）
     */
    int insert(UserSocialBindingPO po);

}
