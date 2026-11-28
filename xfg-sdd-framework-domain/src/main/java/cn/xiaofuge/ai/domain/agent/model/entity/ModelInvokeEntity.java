package cn.xiaofuge.ai.domain.agent.model.entity;

import cn.xiaofuge.ai.domain.agent.service.tool.AbstractAgentTool;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 模型调用实体：无状态 Port 的入参载体
 * 携带模型配置（由 domain 仓储编排查得）与消息上下文，基础设施 Port 只消费不查库
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModelInvokeEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 模型配置（凭证与参数来源） */
    private ModelConfigEntity modelConfig;

    /** 系统提示词 */
    private String systemPrompt;

    /** 消息上下文 */
    private List<MessageEntity> messages;

    /** 本次调用开放给模型的工具（可为空） */
    private List<AbstractAgentTool> tools;

}
