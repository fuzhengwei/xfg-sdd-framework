package cn.xiaofuge.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 注册请求 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthRegisterRequestDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 登录名（唯一） */
    private String username;

    /** 登录密码（明文传输，服务端 BCrypt 存储） */
    private String password;

    /** 昵称（可选，默认取登录名） */
    private String nickname;

    /** 手机号（可选，注册即绑定，支持后续短信登录） */
    private String phone;

    /** 邮箱（可选但推荐；提供则必须携带邮箱验证码，注册即绑定，支持后续邮箱登录） */
    private String email;

    /** 邮箱验证码（email 非空时必填；先调 /auth/email/send-code 获取） */
    private String emailCode;

}
