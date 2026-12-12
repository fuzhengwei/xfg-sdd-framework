package cn.xiaofuge.domain.auth.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登录命令实体（统一登录入口的入参命令）
 * <p>
 * 按登录方式仅对应字段有值：password → username/password；
 * sms → phone/smsCode；social_wechat → socialCode；qrcode → qrTicket。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LoginCommandEntity {

    /** 登录方式 code：password / sms / social_wechat / qrcode */
    private String loginType;

    /** 登录名（password 方式） */
    private String username;

    /** 登录密码（password 方式） */
    private String password;

    /** 手机号（sms 方式） */
    private String phone;

    /** 邮箱（email_code 方式） */
    private String email;

    /** 邮箱验证码（email_code 方式） */
    private String emailCode;

    /** 短信验证码（sms 方式） */
    private String smsCode;

    /** 社交平台授权码（social_wechat 方式） */
    private String socialCode;

    /** 扫码登录票据（qrcode 方式） */
    private String qrTicket;

    /** 开放平台登录票据（ticket 方式，外部应用经开放接口换发、一次性消费） */
    private String ticket;

    /** 客户端 IP（登录日志与风控） */
    private String ip;

}
