package cn.xiaofuge.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * IM Bot 注册请求/响应与绑定请求 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImBotRequestDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Bot 名称（注册用） */
    private String name;

    /** 来源 harness 标注（注册用，如 deepseek-harness） */
    private String endpointDesc;

    /** 会话ID（绑定用） */
    private String conversationId;

    /** Bot 标识（绑定用） */
    private String botId;

    /** 触发策略 AT_MENTION/MANUAL/AUTO（绑定用） */
    private String triggerPolicy;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RegisterResponseDTO implements Serializable {
        private static final long serialVersionUID = 1L;
        private String botId;
        private String botToken;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BindingResponseDTO implements Serializable {
        private static final long serialVersionUID = 1L;
        private String conversationId;
        private String botId;
        private String triggerPolicy;
        private String status;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OnlineResponseDTO implements Serializable {
        private static final long serialVersionUID = 1L;
        private String memberId;
        private String memberType;
        private Boolean online;
    }

    /** 触发事件（/bot/my/triggers 补拉结果；id 为全局游标，Agent 持久化最大 id 续拉） */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TriggerEventResponseDTO implements Serializable {
        private static final long serialVersionUID = 1L;
        private Long id;
        private String conversationId;
        private Long triggerSeq;
        private String policy;
        private java.util.Date createTime;
    }

}
