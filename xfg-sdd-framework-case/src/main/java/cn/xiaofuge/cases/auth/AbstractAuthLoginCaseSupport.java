package cn.xiaofuge.cases.auth;

import cn.bugstack.wrench.design.framework.tree.AbstractMultiThreadStrategyRouter;
import cn.xiaofuge.cases.auth.factory.DefaultAuthLoginCaseFactory;
import cn.xiaofuge.domain.auth.model.aggregate.UserAggregate;
import cn.xiaofuge.domain.auth.model.entity.AuthTokenEntity;
import cn.xiaofuge.domain.auth.model.entity.LoginCommandEntity;
import cn.xiaofuge.domain.auth.service.IAuthService;
import jakarta.annotation.Resource;

/**
 * 认证登录用例节点抽象骨架
 * <p>
 * 承接 wrench 策略树编排（AbstractMultiThreadStrategyRouter）：
 * 统一持有各节点共用的领域服务，具体节点继承本类，
 * 在 doApply 中调用领域能力、在 get 中路由下一节点。
 */
public abstract class AbstractAuthLoginCaseSupport extends
        AbstractMultiThreadStrategyRouter<LoginCommandEntity, DefaultAuthLoginCaseFactory.DynamicContext, AuthTokenEntity> {

    /** 认证领域服务（策略路由/签发令牌/校验访问令牌） */
    @Resource
    protected IAuthService authService;

    @Override
    protected void multiThread(LoginCommandEntity requestParameter,
                               DefaultAuthLoginCaseFactory.DynamicContext dynamicContext) {
        // 本用例为串行编排，无并行分支
    }

}
