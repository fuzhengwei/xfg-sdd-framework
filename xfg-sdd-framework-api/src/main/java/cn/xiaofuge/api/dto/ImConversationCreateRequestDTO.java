package cn.xiaofuge.api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * IM 建会话请求 DTO（SINGLE 需 targetUserId；GROUP 需 name + memberUserIds；AGENT 需 name）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImConversationCreateRequestDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 会话类型 SINGLE/GROUP/AGENT */
    private String type;

    /** 会话名称 */
    private String name;

    /** 单聊目标用户ID */
    private String targetUserId;

    /** 群聊初始成员用户ID列表 */
    private List<String> memberUserIds;

}
