package cn.xiaofuge.ai.cases.agent.node;

import cn.xiaofuge.ai.cases.agent.AbstractAgentChatCaseSupport;
import cn.xiaofuge.ai.cases.agent.factory.DefaultAgentChatCaseFactory;
import cn.xiaofuge.ai.domain.agent.model.entity.ChatRequestEntity;
import cn.xiaofuge.ai.domain.agent.model.entity.ChatResponseEntity;
import cn.xiaofuge.ai.domain.agent.model.entity.ModelInvokeEntity;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Agent Loop 节点 —— 组装模型调用实体（配置 + 系统提示词 + 上下文 + 工具清单），
 * 驱动模型-工具循环；流式请求（上下文携带 onDelta）经 Port 增量外推
 */
@Slf4j
@Service("agentChatAgentLoopNode")
public class AgentLoopNode extends AbstractAgentChatCaseSupport {

    @Resource(name = "agentChatPersistNode")
    private PersistNode persistNode;

    @Override
    protected ChatResponseEntity doApply(ChatRequestEntity requestParameter,
                                         DefaultAgentChatCaseFactory.DynamicContext dynamicContext) throws Exception {
        ModelInvokeEntity invoke = ModelInvokeEntity.builder()
                .modelConfig(dynamicContext.getModelConfig())
                .systemPrompt(systemPrompt)
                .messages(dynamicContext.getContextMessages())
                .tools(agentToolbox.listTools())
                .build();

        dynamicContext.setResult(agentLoopService.run(invoke, dynamicContext.getOnDelta()));

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<ChatRequestEntity, DefaultAgentChatCaseFactory.DynamicContext, ChatResponseEntity> get(
            ChatRequestEntity requestParameter, DefaultAgentChatCaseFactory.DynamicContext dynamicContext) {
        return persistNode;
    }

}
