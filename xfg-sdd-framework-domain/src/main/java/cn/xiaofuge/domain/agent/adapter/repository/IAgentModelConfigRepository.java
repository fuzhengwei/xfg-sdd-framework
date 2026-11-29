package cn.xiaofuge.domain.agent.adapter.repository;

import cn.xiaofuge.domain.agent.model.entity.ModelConfigEntity;

import java.util.List;

/**
 * Agent 模型配置仓储接口（domain 定义、infrastructure 实现）
 * 用户自定义模型配置的读取入口；domain 编排时经此查库取回配置实体再调用 IAiModelPort
 */
public interface IAgentModelConfigRepository {

    /**
     * 按 ID 查询启用的模型配置
     */
    ModelConfigEntity queryEnabledById(Long configId);

    /**
     * 按用户查询模型配置列表（仅启用）
     */
    List<ModelConfigEntity> queryByUserId(String userId);

    /**
     * 平台共享模型配置（user_id='platform'），供未指定 modelConfigId 的平台级场景回落
     */
    ModelConfigEntity queryPlatformDefault();

}
