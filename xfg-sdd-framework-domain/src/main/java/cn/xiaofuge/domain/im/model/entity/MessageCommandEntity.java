package cn.xiaofuge.domain.im.model.entity;

import cn.xiaofuge.domain.im.model.valobj.MessageTypeEnumVO;
import cn.xiaofuge.domain.im.model.valobj.MemberTypeEnumVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 发送消息命令实体（HTTP 与 WS 两条入口共用）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageCommandEntity {

    /** 会话ID */
    private String conversationId;

    /** 发送者标识 */
    private String senderId;

    /** 发送者类型 */
    private MemberTypeEnumVO senderType;

    /** 消息类型 */
    private MessageTypeEnumVO msgType;

    /** 消息内容 */
    private String content;

    /** 引用的消息 seq（可空） */
    private Long replyToSeq;

    /** 客户端幂等请求 ID（可空） */
    private String clientReqId;

}
