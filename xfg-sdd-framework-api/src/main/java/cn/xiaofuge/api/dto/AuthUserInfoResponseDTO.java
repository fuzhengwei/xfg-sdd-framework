package cn.xiaofuge.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 当前登录用户信息响应 DTO（安全视图，不含任何凭据）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthUserInfoResponseDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户ID */
    private String userId;

    /** 登录名 */
    private String username;

    /** 昵称 */
    private String nickname;

    /** 头像地址（社交登录取平台头像；可空） */
    private String avatar;

    /** 个人简介（支持表情；可空） */
    private String bio;

    /** 手机号（脱敏） */
    private String phone;

    /** 邮箱（脱敏：ab****@gmail.com） */
    private String email;

    /** 社交平台账号名（GitHub login 等，绑定了社交平台时展示） */
    private String platformLogin;

    /** 账号状态 */
    private String status;

}
