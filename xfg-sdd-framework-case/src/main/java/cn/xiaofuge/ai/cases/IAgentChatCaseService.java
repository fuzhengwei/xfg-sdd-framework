package cn.xiaofuge.ai.cases;

import cn.xiaofuge.ai.domain.agent.model.entity.ChatRequestEntity;
import cn.xiaofuge.ai.domain.agent.model.entity.ChatResponseEntity;

import java.util.function.Consumer;

/**
 * Agent 聊天用例服务接口
 */
public interface IAgentChatCaseService {

    /**
     * 单轮 Agent 对话
     */
    ChatResponseEntity chat(ChatRequestEntity requestEntity);

    /**
     * 流式 Agent 对话：文本增量经 onDelta 外推（供 SSE 推送），返回值为聚合后的完整回复
     */
    ChatResponseEntity chatStream(ChatRequestEntity requestEntity, Consumer<String> onDelta);

}
