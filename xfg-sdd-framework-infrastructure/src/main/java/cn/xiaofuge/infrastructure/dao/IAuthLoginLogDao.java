package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.AuthLoginLogPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 登录日志 DAO
 */
@Mapper
public interface IAuthLoginLogDao {

    /** 写入登录日志 */
    void insert(AuthLoginLogPO authLoginLogPO);

}
