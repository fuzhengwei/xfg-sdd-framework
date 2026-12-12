package cn.xiaofuge.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * IM 消息持久化对象（im_message）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImMessagePO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    private Long id;

    /** 会话ID */
    private String conversationId;

    /** 会话内单调递增序号 */
    private Long seq;

    /** 发送者标识 */
    private String senderId;

    /** 发送者类型：USER/BOT */
    private String senderType;

    /** 消息类型：TEXT/IMAGE/FILE/SYSTEM */
    private String msgType;

    /** 消息内容 */
    private String content;

    /** 引用的消息 seq */
    private Long replyToSeq;

    /** 客户端幂等请求 ID */
    private String reqId;

    /** 创建时间 */
    private Date createTime;

}
