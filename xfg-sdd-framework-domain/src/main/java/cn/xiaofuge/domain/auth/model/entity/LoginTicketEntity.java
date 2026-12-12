package cn.xiaofuge.domain.auth.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 开放平台登录票据实体（外部应用预置账号 + 换发一次性票据的结果）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginTicketEntity {

    /** 一次性登录票据（前端凭此以 loginType=ticket 调 /auth/login 换取令牌） */
    private String ticket;

    /** 业务用户ID */
    private String userId;

    /** 登录名 */
    private String username;

    /** 昵称 */
    private String nickname;

    /** 本次是否新建账号（false = 复用已有账号） */
    private Boolean created;

}
