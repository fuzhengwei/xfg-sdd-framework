package cn.xiaofuge.domain.im.model.entity;

import cn.xiaofuge.domain.im.model.valobj.MessageTypeEnumVO;
import cn.xiaofuge.domain.im.model.valobj.MemberTypeEnumVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * IM 消息实体（消息流中的单条消息，seq 为会话内唯一事实序号）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageEntity {

    /** 会话ID */
    private String conversationId;

    /** 会话内单调递增序号（排序 / 断线续传 / 增量同步唯一依据） */
    private Long seq;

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

    /** 服务端落库时间 */
    private Date createTime;

}
