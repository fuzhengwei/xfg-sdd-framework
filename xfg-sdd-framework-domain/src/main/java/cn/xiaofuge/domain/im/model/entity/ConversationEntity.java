package cn.xiaofuge.domain.im.model.entity;

import cn.xiaofuge.domain.im.model.valobj.ConversationTypeEnumVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * IM 会话实体（对话即房间）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConversationEntity {

    /** 会话ID */
    private String conversationId;

    /** 会话类型 */
    private ConversationTypeEnumVO type;

    /** 会话名称（单聊为空，前端取对方信息渲染） */
    private String name;

    /** 发起人（USER） */
    private String ownerId;

    /** 单聊去重键 min_max（群聊 / Agent 会话为空） */
    private String pairKey;

    /** 创建时间 */
    private Date createTime;

}
