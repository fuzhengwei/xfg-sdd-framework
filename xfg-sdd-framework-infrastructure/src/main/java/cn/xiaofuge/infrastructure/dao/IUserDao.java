package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.UserPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户 DAO
 */
@Mapper
public interface IUserDao {

    UserPO queryByUsername(String username);

    UserPO queryByPhone(String phone);

    UserPO queryByUserId(String userId);

    void insert(UserPO userPO);

}
