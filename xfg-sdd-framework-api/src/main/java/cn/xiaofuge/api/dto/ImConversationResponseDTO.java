package cn.xiaofuge.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * IM 会话 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImConversationResponseDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 会话ID */
    private String conversationId;

    /** 类型 SINGLE/GROUP/AGENT */
    private String type;

    /** 会话名称（单聊为空，前端以对方昵称渲染） */
    private String name;

    /** 发起人用户ID */
    private String ownerId;

    /** 会话当前最大 seq（未读计算基准） */
    private Long lastSeq;

    /** 成员数（可选返回） */
    private Integer memberCount;

    /** 单聊对方的展示信息（type=SINGLE 时填充） */
    private ImUserResponseDTO peerUser;

    /** 最后一条消息摘要（会话列表预览；无消息为 null） */
    private LastMessageDTO lastMessage;

    /** 最后一条消息摘要 */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LastMessageDTO implements Serializable {

        private static final long serialVersionUID = 1L;

        /** 发送者昵称 */
        private String senderName;

        /** 消息类型 TEXT/IMAGE/FILE/SYSTEM（列表预览按类型显示 [图片]/[文件]） */
        private String msgType;

        /** 文本内容 */
        private String content;

        /** 服务端 seq */
        private Long seq;

        /** 发送时间（毫秒时间戳，列表时间显示用） */
        private Long createTime;
    }

    /** 成员 DTO（成员列表接口复用） */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MemberDTO implements Serializable {
        private static final long serialVersionUID = 1L;
        private String memberId;
        private String memberType;
        private String role;
    }

    /** 成员列表响应 */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MemberListDTO implements Serializable {
        private static final long serialVersionUID = 1L;
        private String conversationId;
        private List<MemberDTO> members;
    }

}
