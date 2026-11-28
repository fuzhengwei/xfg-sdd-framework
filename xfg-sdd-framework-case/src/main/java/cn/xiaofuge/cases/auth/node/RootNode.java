package cn.xiaofuge.cases.auth.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.xiaofuge.cases.auth.AbstractAuthLoginCaseSupport;
import cn.xiaofuge.cases.auth.factory.DefaultAuthLoginCaseFactory;
import cn.xiaofuge.domain.auth.model.entity.AuthTokenEntity;
import cn.xiaofuge.domain.auth.model.entity.LoginCommandEntity;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 根节点 —— 登录用例流程入口
 */
@Slf4j
@Service("authLoginRootNode")
public class RootNode extends AbstractAuthLoginCaseSupport {

    @Resource(name = "authLoginVerifyCredentialNode")
    private VerifyCredentialNode verifyCredentialNode;

    @Override
    protected AuthTokenEntity doApply(LoginCommandEntity requestParameter,
                                      DefaultAuthLoginCaseFactory.DynamicContext dynamicContext) throws Exception {
        log.info("认证登录编排 RootNode. loginType={} ip={}", requestParameter.getLoginType(), requestParameter.getIp());
        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<LoginCommandEntity, DefaultAuthLoginCaseFactory.DynamicContext, AuthTokenEntity> get(
            LoginCommandEntity requestParameter, DefaultAuthLoginCaseFactory.DynamicContext dynamicContext) {
        return verifyCredentialNode;
    }

}
