package cn.xiaofuge.api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * IM 发送消息请求 DTO（HTTP 兜底入口，与 WS MSG_SEND 等价）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImMessageSendRequestDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 会话ID */
    private String conversationId;

    /** 消息类型（默认 TEXT） */
    private String msgType;

    /** 消息内容 */
    private String content;

    /** 引用消息 seq（可空） */
    private Long replyToSeq;

    /** 客户端幂等请求 ID（可空） */
    private String clientReqId;

}
