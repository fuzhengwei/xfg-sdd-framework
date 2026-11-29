package cn.xiaofuge.cases.agent.node;

import cn.xiaofuge.cases.agent.AbstractAgentChatCaseSupport;
import cn.xiaofuge.cases.agent.factory.DefaultAgentChatCaseFactory;
import cn.xiaofuge.domain.agent.model.entity.AgentSessionEntity;
import cn.xiaofuge.domain.agent.model.entity.ChatRequestEntity;
import cn.xiaofuge.domain.agent.model.entity.ChatResponseEntity;
import cn.xiaofuge.domain.agent.model.entity.MessageEntity;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 会话与上下文节点 —— 会话保障（新建/校验）+ 历史压缩策略路由，产出对话上下文
 */
@Slf4j
@Service("agentChatBuildContextNode")
public class BuildContextNode extends AbstractAgentChatCaseSupport {

    @Resource(name = "agentChatAgentLoopNode")
    private AgentLoopNode agentLoopNode;

    @Override
    protected ChatResponseEntity doApply(ChatRequestEntity requestParameter,
                                         DefaultAgentChatCaseFactory.DynamicContext dynamicContext) throws Exception {
        AgentSessionEntity session = agentSessionService.ensureSession(
                requestParameter, dynamicContext.getModelConfig().getId());
        List<MessageEntity> contextMessages = agentSessionService.buildContext(
                session, requestParameter.getInput(), dynamicContext.getModelConfig());
        dynamicContext.setSession(session);
        dynamicContext.setContextMessages(contextMessages);

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<ChatRequestEntity, DefaultAgentChatCaseFactory.DynamicContext, ChatResponseEntity> get(
            ChatRequestEntity requestParameter, DefaultAgentChatCaseFactory.DynamicContext dynamicContext) {
        return agentLoopNode;
    }

}
