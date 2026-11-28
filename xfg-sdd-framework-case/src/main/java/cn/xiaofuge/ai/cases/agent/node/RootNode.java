package cn.xiaofuge.ai.cases.agent.node;

import cn.xiaofuge.ai.cases.agent.AbstractAgentChatCaseSupport;
import cn.xiaofuge.ai.cases.agent.factory.DefaultAgentChatCaseFactory;
import cn.xiaofuge.ai.domain.agent.model.entity.ChatRequestEntity;
import cn.xiaofuge.ai.domain.agent.model.entity.ChatResponseEntity;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 根节点 —— Agent 聊天用例流程入口
 */
@Slf4j
@Service("agentChatRootNode")
public class RootNode extends AbstractAgentChatCaseSupport {

    @Resource(name = "agentChatInputGuardNode")
    private InputGuardNode inputGuardNode;

    @Override
    protected ChatResponseEntity doApply(ChatRequestEntity requestParameter,
                                         DefaultAgentChatCaseFactory.DynamicContext dynamicContext) throws Exception {
        try {
            log.info("Agent 聊天编排 RootNode. userId={} sessionId={} modelConfigId={}",
                    requestParameter.getUserId(), requestParameter.getSessionId(), requestParameter.getModelConfigId());
            return router(requestParameter, dynamicContext);
        } catch (Exception e) {
            log.error("Agent 聊天编排 RootNode 异常. request={}", requestParameter, e);
            throw e;
        }
    }

    @Override
    public StrategyHandler<ChatRequestEntity, DefaultAgentChatCaseFactory.DynamicContext, ChatResponseEntity> get(
            ChatRequestEntity requestParameter, DefaultAgentChatCaseFactory.DynamicContext dynamicContext) {
        return inputGuardNode;
    }

}
