package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.AdminUserPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 管理后台账号 DAO（admin_user）
 */
@Mapper
public interface IAdminUserDao {

    /** 按登录名查询 */
    AdminUserPO queryByUsername(@Param("username") String username);

    /** 新增管理账号 */
    void insert(AdminUserPO adminUserPO);

}
