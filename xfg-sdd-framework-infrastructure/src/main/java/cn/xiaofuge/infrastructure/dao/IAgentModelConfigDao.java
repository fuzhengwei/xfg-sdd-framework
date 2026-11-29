package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.AgentModelConfigPO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * Agent 模型配置 DAO
 */
@Mapper
public interface IAgentModelConfigDao {

    /** 按主键查询 */
    AgentModelConfigPO queryById(Long id);

    /** 按用户查询模型配置列表 */
    List<AgentModelConfigPO> queryByUserId(String userId);

    /** 平台共享模型配置（user_id='platform'，已启用，最早一条） */
    AgentModelConfigPO queryPlatformDefault();

}
