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
 * 凭据校验节点 —— 进入领域策略路由（策略模式核心入口）
 * <p>
 * IAuthService.verifyIdentity 内部按 loginType 路由到对应登录策略，
 * 校验失败抛 AppException 由 Trigger 统一收口。
 */
@Slf4j
@Service("authLoginVerifyCredentialNode")
public class VerifyCredentialNode extends AbstractAuthLoginCaseSupport {

    @Resource(name = "authLoginCheckUserStatusNode")
    private CheckUserStatusNode checkUserStatusNode;

    @Override
    protected AuthTokenEntity doApply(LoginCommandEntity requestParameter,
                                      DefaultAuthLoginCaseFactory.DynamicContext dynamicContext) throws Exception {
        // 策略路由：password/sms/social_wechat/qrcode → 对应登录策略
        UserAggregate user = authService.verifyIdentity(requestParameter);
        dynamicContext.setUser(user);
        log.info("凭据校验通过. userId={}", user.getUserId());

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<LoginCommandEntity, DefaultAuthLoginCaseFactory.DynamicContext, AuthTokenEntity> get(
            LoginCommandEntity requestParameter, DefaultAuthLoginCaseFactory.DynamicContext dynamicContext) {
        return checkUserStatusNode;
    }

}
