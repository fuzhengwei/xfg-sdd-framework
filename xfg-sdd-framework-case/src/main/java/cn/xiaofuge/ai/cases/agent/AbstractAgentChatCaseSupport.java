package cn.xiaofuge.ai.cases.agent;

import cn.bugstack.wrench.design.framework.link.model2.chain.BusinessLinkedList;
import cn.bugstack.wrench.design.framework.tree.AbstractMultiThreadStrategyRouter;
import cn.xiaofuge.ai.cases.agent.factory.DefaultAgentChatCaseFactory;
import cn.xiaofuge.ai.domain.agent.adapter.repository.IAgentModelConfigRepository;
import cn.xiaofuge.ai.domain.agent.model.entity.ChatRequestEntity;
import cn.xiaofuge.ai.domain.agent.model.entity.ChatResponseEntity;
import cn.xiaofuge.ai.domain.agent.model.entity.InputGuardCommandEntity;
import cn.xiaofuge.ai.domain.agent.service.guard.AgentGuardChainFactory;
import cn.xiaofuge.ai.domain.agent.service.loop.AgentLoopService;
import cn.xiaofuge.ai.domain.agent.service.session.AgentSessionService;
import cn.xiaofuge.ai.domain.agent.service.tool.AgentToolbox;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;

/**
 * Agent 聊天用例节点抽象骨架
 * <p>
 * 承接 wrench 策略树编排（AbstractMultiThreadStrategyRouter）：
 * 统一持有各节点共用的领域服务与护栏链，具体节点继承本类，
 * 在 doApply 中调用领域能力、在 get 中路由下一节点。
 */
public abstract class AbstractAgentChatCaseSupport extends
        AbstractMultiThreadStrategyRouter<ChatRequestEntity, DefaultAgentChatCaseFactory.DynamicContext, ChatResponseEntity> {

    /** 输入护栏责任链（domain） */
    @Resource
    @Qualifier("agentInputGuardChain")
    protected BusinessLinkedList<InputGuardCommandEntity, AgentGuardChainFactory.InputGuardContext, Boolean> inputGuardChain;

    /** 模型配置仓储接口（domain 定义、infrastructure 实现查库） */
    @Resource
    protected IAgentModelConfigRepository modelConfigRepository;

    /** 会话领域服务（会话保障/上下文构建/持久化） */
    @Resource
    protected AgentSessionService agentSessionService;

    /** Agent Loop 领域服务（模型-工具循环） */
    @Resource
    protected AgentLoopService agentLoopService;

    /** 工具箱（开放给模型的工具清单） */
    @Resource
    protected AgentToolbox agentToolbox;

    @Value("${agent.system-prompt:你是一个高效的智能助手，回答简洁准确。可以使用提供的工具完成任务。}")
    protected String systemPrompt;

    @Override
    protected void multiThread(ChatRequestEntity requestParameter,
                               DefaultAgentChatCaseFactory.DynamicContext dynamicContext) {
        // 本用例为串行编排，无并行分支
    }

}
