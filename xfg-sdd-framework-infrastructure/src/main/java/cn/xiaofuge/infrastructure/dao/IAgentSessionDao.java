package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.AgentSessionPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * Agent 会话 DAO
 */
@Mapper
public interface IAgentSessionDao {

    AgentSessionPO queryBySessionId(String sessionId);

    void insert(AgentSessionPO agentSessionPO);

}
