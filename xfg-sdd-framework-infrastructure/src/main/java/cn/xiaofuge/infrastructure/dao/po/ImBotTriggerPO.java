package cn.xiaofuge.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * IM Agent 触发事件持久化对象（im_bot_trigger，可补拉的触发事件流）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImBotTriggerPO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 全局自增游标（Agent 补拉锚点） */
    private Long id;

    /** Bot 标识 */
    private String botId;

    /** 会话ID */
    private String conversationId;

    /** 触发消息在会话内的 seq */
    private Long triggerSeq;

    /** 命中的触发策略编码 */
    private String policy;

    /** 落库时间 */
    private Date createTime;

}
