package cn.xiaofuge.domain.auth.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 注册命令实体
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RegisterCommandEntity {

    /** 登录名 */
    private String username;

    /** 登录密码（明文，由领域服务负责 BCrypt 加密） */
    private String password;

    /** 昵称（可空，默认取登录名） */
    private String nickname;

    /** 手机号（可空，注册即绑定，支持后续短信登录） */
    private String phone;

    /** 邮箱（可空；提供则必须携带邮箱验证码，注册即绑定，支持后续邮箱登录） */
    private String email;

    /** 邮箱验证码（email 非空时必填） */
    private String emailCode;

    /** 客户端 IP */
    private String ip;

}
