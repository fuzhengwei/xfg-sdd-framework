package cn.xiaofuge.ai.domain.agent.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 聊天请求实体（领域入参）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatRequestEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户ID */
    private String userId;

    /** 会话ID；为空则新建会话 */
    private String sessionId;

    /** 模型配置ID（用户自定义模型配置） */
    private Long modelConfigId;

    /** 用户输入 */
    private String input;

}
