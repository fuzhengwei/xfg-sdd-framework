package cn.xiaofuge.cases.auth;

import cn.xiaofuge.cases.IAuthLoginCaseService;
import cn.xiaofuge.cases.auth.factory.DefaultAuthLoginCaseFactory;
import cn.xiaofuge.domain.auth.model.entity.AuthTokenEntity;
import cn.xiaofuge.domain.auth.model.entity.LoginCommandEntity;
import cn.xiaofuge.types.exception.AppException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 认证登录用例编排服务
 * <p>
 * 只负责：工厂取流程入口 → 构建动态上下文 → 驱动策略树 → 异常统一收口（AppException 原样抛出）。
 */
@Slf4j
@Service
public class AuthLoginCaseService implements IAuthLoginCaseService {

    private final DefaultAuthLoginCaseFactory authLoginCaseFactory;

    public AuthLoginCaseService(DefaultAuthLoginCaseFactory authLoginCaseFactory) {
        this.authLoginCaseFactory = authLoginCaseFactory;
    }

    @Override
    public AuthTokenEntity login(LoginCommandEntity command) {
        try {
            // 1. 取流程入口（根节点）
            var strategyHandler = authLoginCaseFactory.strategyHandler();

            // 2. 构建动态上下文
            DefaultAuthLoginCaseFactory.DynamicContext dynamicContext =
                    new DefaultAuthLoginCaseFactory.DynamicContext();

            // 3. 驱动策略树：RootNode → VerifyCredential → CheckUserStatus → IssueToken → PersistLogin
            return strategyHandler.apply(command, dynamicContext);
        } catch (AppException e) {
            // 业务异常原样上抛，Trigger 统一转 Response
            throw e;
        } catch (Exception e) {
            log.error("登录用例编排异常. loginType={}", command.getLoginType(), e);
            throw new AppException("0001", "登录流程异常", e);
        }
    }

}
