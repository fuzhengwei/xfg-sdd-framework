package cn.xiaofuge.ai.cases.agent;

import cn.xiaofuge.ai.cases.IAgentChatCaseService;
import cn.xiaofuge.ai.cases.agent.factory.DefaultAgentChatCaseFactory;
import cn.xiaofuge.ai.domain.agent.model.entity.ChatRequestEntity;
import cn.xiaofuge.ai.domain.agent.model.entity.ChatResponseEntity;
import cn.xiaofuge.ai.types.enums.ResponseCode;
import cn.xiaofuge.ai.types.exception.AppException;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.function.Consumer;

/**
 * Agent 聊天用例服务（应用层编排入口）
 * <p>
 * 用例流程（护栏 → 装载配置 → 会话上下文 → Agent Loop → 持久化）由
 * 策略树节点编排（参考 ai-mcp-gateway 的 factory + AbstractSupport + node 模式），
 * 本服务只负责：取流程处理器 → 构建动态上下文 → 驱动流程 → 统一异常收口。
 * 同步与流式共用同一条树，差异仅在于上下文是否携带流式增量回调（onDelta）。
 */
@Slf4j
@Service
public class AgentChatCaseService implements IAgentChatCaseService {

    @Resource
    private DefaultAgentChatCaseFactory agentChatCaseFactory;

    @Override
    public ChatResponseEntity chat(ChatRequestEntity requestEntity) {
        return invokeFlow(requestEntity, null);
    }

    @Override
    public ChatResponseEntity chatStream(ChatRequestEntity requestEntity, Consumer<String> onDelta) {
        return invokeFlow(requestEntity, onDelta);
    }

    /**
     * 驱动编排流程（AppException 原样抛出供 trigger 转码，其余异常统一收口）
     */
    private ChatResponseEntity invokeFlow(ChatRequestEntity requestEntity, Consumer<String> onDelta) {
        try {
            StrategyHandler<ChatRequestEntity, DefaultAgentChatCaseFactory.DynamicContext, ChatResponseEntity>
                    strategyHandler = agentChatCaseFactory.strategyHandler();
            return strategyHandler.apply(requestEntity,
                    DefaultAgentChatCaseFactory.DynamicContext.builder()
                            .onDelta(onDelta)
                            .build());
        } catch (AppException e) {
            throw e;
        } catch (Exception e) {
            log.error("Agent 聊天用例编排异常", e);
            throw new AppException(ResponseCode.UN_ERROR.getCode(), "Agent 聊天执行异常");
        }
    }

}
