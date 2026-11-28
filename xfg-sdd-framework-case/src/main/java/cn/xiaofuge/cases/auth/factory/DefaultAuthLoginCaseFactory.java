package cn.xiaofuge.cases.auth.factory;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.xiaofuge.cases.auth.node.RootNode;
import cn.xiaofuge.domain.auth.model.aggregate.UserAggregate;
import cn.xiaofuge.domain.auth.model.entity.AuthTokenEntity;
import cn.xiaofuge.domain.auth.model.entity.LoginCommandEntity;
import jakarta.annotation.Resource;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 认证登录用例流程工厂
 * <p>
 * 提供流程入口（根节点策略处理器）与动态上下文（跨节点传递中间产物）。
 * 流程：RootNode → VerifyCredentialNode → CheckUserStatusNode → IssueTokenNode → PersistLoginNode
 */
@Service
public class DefaultAuthLoginCaseFactory {

    @Resource(name = "authLoginRootNode")
    private RootNode rootNode;

    /**
     * 获取流程处理器（根节点）
     */
    public StrategyHandler<LoginCommandEntity, DynamicContext, AuthTokenEntity> strategyHandler() {
        return rootNode;
    }

    /**
     * 动态上下文：承载流程执行中的共享数据
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode(callSuper = false)
    public static class DynamicContext extends cn.bugstack.wrench.design.framework.tree.DynamicContext {

        /** 装载并校验通过的用户聚合（VerifyCredentialNode 产出） */
        private UserAggregate user;

        /** 签发的双令牌（IssueTokenNode 产出） */
        private AuthTokenEntity authToken;

    }

}
