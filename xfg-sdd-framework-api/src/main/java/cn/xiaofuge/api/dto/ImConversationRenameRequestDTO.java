package cn.xiaofuge.api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * IM 群聊改名请求 DTO（群主/管理员修改群聊名称）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImConversationRenameRequestDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 会话ID */
    private String conversationId;

    /** 新群名称（1-32 字符） */
    private String name;

}
