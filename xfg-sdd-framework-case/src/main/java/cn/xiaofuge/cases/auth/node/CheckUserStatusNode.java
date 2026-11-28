package cn.xiaofuge.cases.auth.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.xiaofuge.cases.auth.AbstractAuthLoginCaseSupport;
import cn.xiaofuge.cases.auth.factory.DefaultAuthLoginCaseFactory;
import cn.xiaofuge.domain.auth.model.aggregate.UserAggregate;
import cn.xiaofuge.domain.auth.model.entity.AuthTokenEntity;
import cn.xiaofuge.domain.auth.model.entity.LoginCommandEntity;
import cn.xiaofuge.domain.auth.model.valobj.UserStatusEnumVO;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * 用户状态检查节点 —— 凭据通过后再校验账号可用性
 */
@Slf4j
@Service("authLoginCheckUserStatusNode")
public class CheckUserStatusNode extends AbstractAuthLoginCaseSupport {

    @Resource(name = "authLoginIssueTokenNode")
    private IssueTokenNode issueTokenNode;

    @Override
    protected AuthTokenEntity doApply(LoginCommandEntity requestParameter,
                                      DefaultAuthLoginCaseFactory.DynamicContext dynamicContext) throws Exception {
        UserAggregate user = dynamicContext.getUser();
        if (!Objects.equals(UserStatusEnumVO.NORMAL, user.getStatus())) {
            log.warn("账号状态异常，拒绝登录. userId={} status={}", user.getUserId(), user.getStatus());
            throw new AppException(ResponseCode.AUTH_USER_DISABLED.getCode(), ResponseCode.AUTH_USER_DISABLED.getInfo());
        }

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<LoginCommandEntity, DefaultAuthLoginCaseFactory.DynamicContext, AuthTokenEntity> get(
            LoginCommandEntity requestParameter, DefaultAuthLoginCaseFactory.DynamicContext dynamicContext) {
        return issueTokenNode;
    }

}
