package cn.xiaofuge.infrastructure.adapter.repository;

import cn.xiaofuge.domain.auth.adapter.repository.IAuthLogRepository;
import cn.xiaofuge.domain.auth.model.entity.LoginLogEntity;
import cn.xiaofuge.domain.auth.model.valobj.LoginResultEnumVO;
import cn.xiaofuge.infrastructure.dao.IAuthLoginLogDao;
import cn.xiaofuge.infrastructure.dao.po.AuthLoginLogPO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Repository;

/**
 * 认证日志仓储实现
 */
@Repository
public class AuthLogRepository implements IAuthLogRepository {

    @Resource
    private IAuthLoginLogDao authLoginLogDao;

    @Override
    public void saveLoginLog(LoginLogEntity log) {
        authLoginLogDao.insert(AuthLoginLogPO.builder()
                .userId(log.getUserId())
                .username(log.getUsername())
                .loginType(log.getLoginType())
                .ip(log.getIp())
                .result(log.getResult() == null ? null : log.getResult().getCode())
                .failReason(log.getFailReason())
                .build());
    }

}
