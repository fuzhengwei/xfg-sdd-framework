package cn.xiaofuge.ai.infrastructure.adapter.repository;

import cn.xiaofuge.ai.domain.agent.adapter.repository.IAgentModelConfigRepository;
import cn.xiaofuge.ai.domain.agent.model.entity.ModelConfigEntity;
import cn.xiaofuge.ai.domain.agent.model.valobj.ModelConfigStatusEnumVO;
import cn.xiaofuge.ai.domain.agent.model.valobj.ProtocolTypeEnumVO;
import cn.xiaofuge.ai.infrastructure.dao.IAgentModelConfigDao;
import cn.xiaofuge.ai.infrastructure.dao.po.AgentModelConfigPO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Agent 模型配置仓储实现（实现 domain 接口，查库取得配置实体回传 domain）
 */
@Repository
public class AgentModelConfigRepository implements IAgentModelConfigRepository {

    @Resource
    private IAgentModelConfigDao agentModelConfigDao;

    @Override
    public ModelConfigEntity queryEnabledById(Long configId) {
        AgentModelConfigPO configPO = agentModelConfigDao.queryById(configId);
        if (null == configPO
                || !ModelConfigStatusEnumVO.ENABLE.getCode().equals(configPO.getStatus())) {
            return null;
        }
        return toEntity(configPO);
    }

    @Override
    public List<ModelConfigEntity> queryByUserId(String userId) {
        return agentModelConfigDao.queryByUserId(userId).stream()
                .map(this::toEntity)
                .toList();
    }

    private ModelConfigEntity toEntity(AgentModelConfigPO configPO) {
        return ModelConfigEntity.builder()
                .id(configPO.getId())
                .configName(configPO.getConfigName())
                .userId(configPO.getUserId())
                .protocolType(ProtocolTypeEnumVO.fromCode(configPO.getProtocolType()))
                .baseUrl(configPO.getBaseUrl())
                .apiKey(configPO.getApiKey())
                .modelName(configPO.getModelName())
                .temperature(configPO.getTemperature())
                .maxTokens(configPO.getMaxTokens())
                .build();
    }

}
