package cn.xiaofuge.ai.infrastructure.dao;

import cn.xiaofuge.ai.infrastructure.dao.po.AgentModelConfigPO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * Agent 模型配置 DAO
 */
@Mapper
public interface IAgentModelConfigDao {

    AgentModelConfigPO queryById(Long id);

    List<AgentModelConfigPO> queryByUserId(String userId);

}
