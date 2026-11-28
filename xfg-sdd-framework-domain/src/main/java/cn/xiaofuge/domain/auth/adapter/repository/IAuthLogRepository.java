package cn.xiaofuge.domain.auth.adapter.repository;

import cn.xiaofuge.domain.auth.model.entity.LoginLogEntity;

/**
 * 认证日志仓储接口（domain 定义、infrastructure 实现）
 */
public interface IAuthLogRepository {

    /**
     * 记录一条登录日志（成功/失败）
     */
    void saveLoginLog(LoginLogEntity log);

}
