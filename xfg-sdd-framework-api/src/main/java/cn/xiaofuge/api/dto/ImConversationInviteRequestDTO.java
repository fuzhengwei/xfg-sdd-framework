package cn.xiaofuge.api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * IM 会话邀请成员请求 DTO（发起人授权好友加入会话）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImConversationInviteRequestDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 会话ID */
    private String conversationId;

    /** 邀请的用户ID列表 */
    private List<String> memberUserIds;

}
