package cn.xiaofuge.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * IM 消息 DTO（HTTP 拉取历史与发送响应共用）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImMessageResponseDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 会话ID */
    private String conversationId;

    /** 会话内单调递增序号 */
    private Long seq;

    /** 发送者标识 */
    private String senderId;

    /** 发送者类型 USER/BOT */
    private String senderType;

    /** 消息类型 */
    private String msgType;

    /** 消息内容 */
    private String content;

    /** 引用消息 seq */
    private Long replyToSeq;

    /** 客户端幂等请求 ID */
    private String clientReqId;

    /** 服务端时间（毫秒） */
    private Long createTime;

}
