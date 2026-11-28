package cn.xiaofuge.ai.infrastructure.dao;

import cn.xiaofuge.ai.infrastructure.dao.po.AgentSessionMessagePO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * Agent 会话消息 DAO
 */
@Mapper
public interface IAgentSessionMessageDao {

    List<AgentSessionMessagePO> queryRecentBySessionId(@Param("sessionId") String sessionId,
                                                       @Param("limit") int limit);

    Integer queryMaxSeq(String sessionId);

    void insert(AgentSessionMessagePO agentSessionMessagePO);

}
