package cn.xiaofuge.ai.cases.agent.node;

import cn.xiaofuge.ai.cases.agent.AbstractAgentChatCaseSupport;
import cn.xiaofuge.ai.cases.agent.factory.DefaultAgentChatCaseFactory;
import cn.xiaofuge.ai.domain.agent.model.entity.ChatRequestEntity;
import cn.xiaofuge.ai.domain.agent.model.entity.ChatResponseEntity;
import cn.xiaofuge.ai.domain.agent.model.entity.InputGuardCommandEntity;
import cn.xiaofuge.ai.domain.agent.service.guard.AgentGuardChainFactory;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 输入护栏节点 —— 调用 domain 护栏责任链（长度/敏感词过滤，违规抛出 AppException）
 */
@Slf4j
@Service("agentChatInputGuardNode")
public class InputGuardNode extends AbstractAgentChatCaseSupport {

    @Resource(name = "agentChatLoadModelConfigNode")
    private LoadModelConfigNode loadModelConfigNode;

    @Override
    protected ChatResponseEntity doApply(ChatRequestEntity requestParameter,
                                         DefaultAgentChatCaseFactory.DynamicContext dynamicContext) throws Exception {
        log.info("Agent 聊天编排 InputGuardNode. 输入长度={}", requestParameter.getInput().length());

        inputGuardChain.apply(new InputGuardCommandEntity(requestParameter.getInput()),
                new AgentGuardChainFactory.InputGuardContext());

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<ChatRequestEntity, DefaultAgentChatCaseFactory.DynamicContext, ChatResponseEntity> get(
            ChatRequestEntity requestParameter, DefaultAgentChatCaseFactory.DynamicContext dynamicContext) {
        return loadModelConfigNode;
    }

}
