package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.AuthLoginLogPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 登录日志 DAO
 */
@Mapper
public interface IAuthLoginLogDao {

    void insert(AuthLoginLogPO authLoginLogPO);

}
