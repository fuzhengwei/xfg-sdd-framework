package cn.xiaofuge.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 开放平台联合登录请求/响应 DTO（外部应用预置成员并换发一次性登录票据）
 * <p>
 * 鉴权：X-App-Token 请求头（auth.open.app-token 配置比对；未配置则接口未启用）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuthOpenTicketRequestDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 登录名（外部应用成员唯一标识，预置账号键；已存在则幂等复用） */
    private String username;

    /** 昵称（可空，缺省用登录名） */
    private String nickname;

    /** 头像 URL（可空） */
    private String avatar;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProvisionResponseDTO implements Serializable {
        private static final long serialVersionUID = 1L;
        /** 一次性登录票据（前端凭此以 loginType=ticket 调 /auth/login 换取令牌；120 秒有效） */
        private String ticket;
        private String userId;
        private String username;
        private String nickname;
        /** 本次是否新建账号 */
        private Boolean created;
    }

}
