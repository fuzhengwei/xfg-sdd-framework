package cn.xiaofuge.cases.auth.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.xiaofuge.cases.auth.AbstractAuthLoginCaseSupport;
import cn.xiaofuge.cases.auth.factory.DefaultAuthLoginCaseFactory;
import cn.xiaofuge.domain.auth.model.aggregate.UserAggregate;
import cn.xiaofuge.domain.auth.model.entity.AuthTokenEntity;
import cn.xiaofuge.domain.auth.model.entity.LoginCommandEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 登录态落地节点 —— 结束节点：成功日志已由策略内记录，此处返回双令牌
 */
@Slf4j
@Service("authLoginPersistLoginNode")
public class PersistLoginNode extends AbstractAuthLoginCaseSupport {

    @Override
    protected AuthTokenEntity doApply(LoginCommandEntity requestParameter,
                                      DefaultAuthLoginCaseFactory.DynamicContext dynamicContext) {
        UserAggregate user = dynamicContext.getUser();
        log.info("登录用例编排完成. userId={} username={}", user.getUserId(), user.getUsername());

        // 结束节点：直接返回结果（get() 交回 defaultStrategyHandler）
        return dynamicContext.getAuthToken();
    }

    @Override
    public StrategyHandler<LoginCommandEntity, DefaultAuthLoginCaseFactory.DynamicContext, AuthTokenEntity> get(
            LoginCommandEntity requestParameter, DefaultAuthLoginCaseFactory.DynamicContext dynamicContext) {
        return defaultStrategyHandler;
    }

}
