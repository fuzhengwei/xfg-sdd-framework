package cn.xiaofuge.ai.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Agent 聊天请求 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentChatRequestDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户ID */
    private String userId;

    /** 会话ID；为空则新建会话 */
    private String sessionId;

    /** 模型配置ID */
    private Long modelConfigId;

    /** 用户输入 */
    private String input;

}
