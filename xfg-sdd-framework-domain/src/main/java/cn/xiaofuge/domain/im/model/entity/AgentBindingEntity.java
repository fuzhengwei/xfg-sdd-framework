package cn.xiaofuge.domain.im.model.entity;

import cn.xiaofuge.domain.im.model.valobj.TriggerPolicyEnumVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Agent 绑定实体（会话 ↔ Bot + 触发策略）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentBindingEntity {

    /** 会话ID */
    private String conversationId;

    /** Bot 标识 */
    private String botId;

    /** 触发策略 */
    private TriggerPolicyEnumVO triggerPolicy;

    /** 状态：ACTIVE / DISABLED */
    private String status;

}
