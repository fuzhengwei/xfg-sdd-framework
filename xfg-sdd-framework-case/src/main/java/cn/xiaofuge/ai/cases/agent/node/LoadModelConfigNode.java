package cn.xiaofuge.ai.cases.agent.node;

import cn.xiaofuge.ai.cases.agent.AbstractAgentChatCaseSupport;
import cn.xiaofuge.ai.cases.agent.factory.DefaultAgentChatCaseFactory;
import cn.xiaofuge.ai.domain.agent.model.entity.ChatRequestEntity;
import cn.xiaofuge.ai.domain.agent.model.entity.ChatResponseEntity;
import cn.xiaofuge.ai.domain.agent.model.entity.ModelConfigEntity;
import cn.xiaofuge.ai.types.enums.ResponseCode;
import cn.xiaofuge.ai.types.exception.AppException;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

/**
 * 装载模型配置节点 —— 经 domain 仓储接口查库（infrastructure 实现）取得启用配置，
 * 放入动态上下文供后续节点使用；配置与执行分离，Port 只消费传入配置
 */
@Slf4j
@Service("agentChatLoadModelConfigNode")
public class LoadModelConfigNode extends AbstractAgentChatCaseSupport {

    @Resource(name = "agentChatBuildContextNode")
    private BuildContextNode buildContextNode;

    @Override
    protected ChatResponseEntity doApply(ChatRequestEntity requestParameter,
                                         DefaultAgentChatCaseFactory.DynamicContext dynamicContext) throws Exception {
        ModelConfigEntity modelConfig = modelConfigRepository.queryEnabledById(requestParameter.getModelConfigId());
        if (null == modelConfig) {
            log.warn("Agent 聊天编排 LoadModelConfigNode. 模型配置不存在或已停用: {}", requestParameter.getModelConfigId());
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(),
                    "模型配置不存在或已停用: " + requestParameter.getModelConfigId());
        }
        // 归属校验：多用户隔离，禁止使用他人模型配置（他人 apiKey 含费用与安全风险）
        if (StringUtils.isNotBlank(requestParameter.getUserId())
                && StringUtils.isNotBlank(modelConfig.getUserId())
                && !requestParameter.getUserId().equals(modelConfig.getUserId())) {
            log.warn("Agent 聊天编排 LoadModelConfigNode. 用户{} 越权使用配置{}", requestParameter.getUserId(), modelConfig.getId());
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(),
                    "无权使用该模型配置: " + requestParameter.getModelConfigId());
        }
        dynamicContext.setModelConfig(modelConfig);

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<ChatRequestEntity, DefaultAgentChatCaseFactory.DynamicContext, ChatResponseEntity> get(
            ChatRequestEntity requestParameter, DefaultAgentChatCaseFactory.DynamicContext dynamicContext) {
        return buildContextNode;
    }

}
