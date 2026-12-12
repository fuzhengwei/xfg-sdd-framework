package cn.xiaofuge.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * IM Agent 绑定持久化对象（im_agent_binding）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImAgentBindingPO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    private Long id;

    /** 会话ID */
    private String conversationId;

    /** Bot 标识 */
    private String botId;

    /** 触发策略：AT_MENTION/MANUAL/AUTO */
    private String triggerPolicy;

    /** 状态：ACTIVE/DISABLED */
    private String status;

    /** 创建时间 */
    private Date createTime;

}
