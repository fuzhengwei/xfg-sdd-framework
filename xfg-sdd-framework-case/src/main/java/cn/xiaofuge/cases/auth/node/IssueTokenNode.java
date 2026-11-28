package cn.xiaofuge.cases.auth.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.xiaofuge.cases.auth.AbstractAuthLoginCaseSupport;
import cn.xiaofuge.cases.auth.factory.DefaultAuthLoginCaseFactory;
import cn.xiaofuge.domain.auth.model.aggregate.UserAggregate;
import cn.xiaofuge.domain.auth.model.entity.AuthTokenEntity;
import cn.xiaofuge.domain.auth.model.entity.LoginCommandEntity;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 令牌签发节点 —— 签发双令牌并写入 Redis 登录态
 */
@Slf4j
@Service("authLoginIssueTokenNode")
public class IssueTokenNode extends AbstractAuthLoginCaseSupport {

    @Resource(name = "authLoginPersistLoginNode")
    private PersistLoginNode persistLoginNode;

    @Override
    protected AuthTokenEntity doApply(LoginCommandEntity requestParameter,
                                      DefaultAuthLoginCaseFactory.DynamicContext dynamicContext) throws Exception {
        UserAggregate user = dynamicContext.getUser();
        AuthTokenEntity authToken = authService.issueToken(user);
        dynamicContext.setAuthToken(authToken);
        log.info("令牌签发完成. userId={}", user.getUserId());

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<LoginCommandEntity, DefaultAuthLoginCaseFactory.DynamicContext, AuthTokenEntity> get(
            LoginCommandEntity requestParameter, DefaultAuthLoginCaseFactory.DynamicContext dynamicContext) {
        return persistLoginNode;
    }

}
