package cn.xiaofuge.ai.domain.agent.adapter.repository;

import cn.xiaofuge.ai.domain.agent.model.entity.AgentSessionEntity;
import cn.xiaofuge.ai.domain.agent.model.entity.SessionMessageEntity;

import java.util.List;

/**
 * Agent 会话仓储接口（domain 定义、infrastructure 实现）
 */
public interface IAgentSessionRepository {

    /**
     * 按会话ID查询会话
     */
    AgentSessionEntity queryBySessionId(String sessionId);

    /**
     * 创建会话
     */
    void createSession(AgentSessionEntity session);

    /**
     * 查询会话最近 N 条消息（按 seq 升序返回）
     */
    List<SessionMessageEntity> queryRecentMessages(String sessionId, int limit);

    /**
     * 查询会话当前最大 seq（无消息返回 0）
     */
    int queryMaxSeq(String sessionId);

    /**
     * 追加一条消息
     */
    void appendMessage(SessionMessageEntity message);

}
