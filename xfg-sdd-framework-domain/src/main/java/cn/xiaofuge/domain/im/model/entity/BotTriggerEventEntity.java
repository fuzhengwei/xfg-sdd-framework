package cn.xiaofuge.domain.im.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * Agent 触发事件实体（im_bot_trigger，可补拉的触发事件流）
 * <p>
 * 触发判定归平台、执行归 harness；WS AGENT_TRIGGERED 仅加速，
 * 本事件流是触发信号的持久事实——Agent 离线后按 id 游标补拉不丢触发。
 * id 为全局自增游标（非会话内 seq），Agent 本地持久化 lastTriggerId 即可续拉。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BotTriggerEventEntity {

    /** 全局自增游标（补拉锚点，返回时由服务端生成） */
    private Long id;

    /** Bot 标识 */
    private String botId;

    /** 会话ID */
    private String conversationId;

    /** 触发消息在会话内的 seq（内容靠 GET /messages 增量拉取，此处不带上下文） */
    private Long triggerSeq;

    /** 命中的触发策略编码 */
    private String policy;

    /** 事件落库时间 */
    private Date createTime;

}
