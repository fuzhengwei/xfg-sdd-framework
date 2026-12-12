package cn.xiaofuge.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * IM 会话成员持久化对象（im_conversation_member）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImConversationMemberPO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    private Long id;

    /** 会话ID */
    private String conversationId;

    /** 成员标识（USER=userId / BOT=botId） */
    private String memberId;

    /** 成员类型：USER/BOT */
    private String memberType;

    /** 角色：OWNER/ADMIN/MEMBER */
    private String role;

}
