package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.AgentSessionPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * Agent 会话 DAO
 */
@Mapper
public interface IAgentSessionDao {

    /** 按会话ID查询 */
    AgentSessionPO queryBySessionId(String sessionId);

    /** 新增会话 */
    void insert(AgentSessionPO agentSessionPO);

}
