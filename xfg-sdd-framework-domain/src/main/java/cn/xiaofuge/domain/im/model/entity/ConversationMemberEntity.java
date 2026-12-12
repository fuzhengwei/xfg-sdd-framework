package cn.xiaofuge.domain.im.model.entity;

import cn.xiaofuge.domain.im.model.valobj.MemberRoleEnumVO;
import cn.xiaofuge.domain.im.model.valobj.MemberTypeEnumVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 会话成员实体（人与 Bot 一视同仁）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConversationMemberEntity {

    /** 会话ID */
    private String conversationId;

    /** 成员标识（USER=userId / BOT=botId） */
    private String memberId;

    /** 成员类型 */
    private MemberTypeEnumVO memberType;

    /** 角色 */
    private MemberRoleEnumVO role;

}
