package cn.xiaofuge.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 邮箱绑定请求 DTO（登录态，GitHub 等社交登录账号绑定邮箱用）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthEmailBindRequestDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 邮箱（唯一，被其他账号占用则拒绝） */
    private String email;

    /** 邮箱验证码（先调 /auth/email/send-code 获取，一次性消费） */
    private String emailCode;

}
