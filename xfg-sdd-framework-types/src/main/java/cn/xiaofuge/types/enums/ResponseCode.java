package cn.xiaofuge.types.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Getter
public enum ResponseCode {

    SUCCESS("0000", "成功"),
    UN_ERROR("0001", "未知失败"),
    ILLEGAL_PARAMETER("0002", "非法参数"),

    // 认证域错误码（1000 段）：用户不存在与密码错误使用同一文案，不泄露账号存在性
    AUTH_USER_NOT_EXIST("1001", "账号或密码错误"),
    AUTH_PASSWORD_ERROR("1002", "账号或密码错误"),
    AUTH_USER_EXIST("1003", "用户名已存在"),
    AUTH_SMS_CODE_ERROR("1004", "短信验证码错误"),
    AUTH_SMS_SEND_LIMIT("1005", "短信发送过于频繁，请稍后再试"),
    AUTH_USER_DISABLED("1006", "账号已被禁用"),
    AUTH_LOGIN_LOCKED("1007", "登录失败次数过多，请稍后再试"),
    AUTH_TOKEN_INVALID("1008", "登录状态无效，请重新登录"),
    AUTH_TOKEN_EXPIRED("1009", "登录已过期，请重新登录"),
    AUTH_QRCODE_EXPIRED("1010", "二维码已过期"),
    AUTH_SOCIAL_AUTH_FAIL("1011", "社交授权失败"),
    ;

    private String code;
    private String info;

}
