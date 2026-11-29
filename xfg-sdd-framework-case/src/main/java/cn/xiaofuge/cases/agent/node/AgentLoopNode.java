package cn.xiaofuge.cases.agent.node;

import cn.xiaofuge.cases.agent.AbstractAgentChatCaseSupport;
import cn.xiaofuge.cases.agent.factory.DefaultAgentChatCaseFactory;
import cn.xiaofuge.domain.agent.model.entity.ChatRequestEntity;
import cn.xiaofuge.domain.agent.model.entity.ChatResponseEntity;
import cn.xiaofuge.domain.agent.model.entity.ModelInvokeEntity;
import cn.xiaofuge.domain.agent.service.tool.ToolContext;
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
        // 场景裁决 + 执行上下文下发：userId 来自请求登录态，scenario 经 yml 配置解析
        String scenario = agentToolbox.resolveScenario(requestParameter.getScenario());
        ToolContext toolContext = ToolContext.builder()
                .userId(requestParameter.getUserId())
                .scenario(scenario)
                .onCard(dynamicContext.getOnCard())
                .build();
        log.info("Agent Loop 场景裁决. userId={} scenario={}", requestParameter.getUserId(), scenario);

        ModelInvokeEntity invoke = ModelInvokeEntity.builder()
                .modelConfig(dynamicContext.getModelConfig())
                .systemPrompt(systemPrompt)
                .messages(dynamicContext.getContextMessages())
                .tools(agentToolbox.listTools(scenario))
                .build();

        dynamicContext.setResult(agentLoopService.run(invoke, toolContext, dynamicContext.getOnDelta()));

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<ChatRequestEntity, DefaultAgentChatCaseFactory.DynamicContext, ChatResponseEntity> get(
            ChatRequestEntity requestParameter, DefaultAgentChatCaseFactory.DynamicContext dynamicContext) {
        return persistNode;
    }

}
