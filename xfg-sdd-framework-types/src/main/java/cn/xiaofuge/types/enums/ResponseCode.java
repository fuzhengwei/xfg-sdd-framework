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
    AUTH_EMAIL_CODE_ERROR("1012", "邮箱验证码错误或已过期"),
    AUTH_EMAIL_SEND_LIMIT("1013", "邮箱验证码发送过于频繁，请稍后再试"),
    AUTH_EMAIL_EXIST("1014", "邮箱已被其他账号绑定"),

    // 商品域错误码（2000 段）
    PRODUCT_NOT_EXIST("2001", "商品不存在"),
    PRODUCT_OFF_SHELF("2002", "商品已下架"),
    SKU_NOT_EXIST("2003", "商品规格不存在"),
    PRODUCT_SOURCE_NOT_SUPPORT("2004", "不支持的商品对接来源"),
    PRODUCT_CHANNEL_INVALID("2005", "商品对接渠道配置无效"),
    PRODUCT_FILE_NOT_EXIST("2006", "商品交付物文件不存在"),
    PRODUCT_FILE_IN_USE("2007", "文件已被商品引用，不可删除"),

    // 交易域错误码（2100 段）
    STOCK_NOT_ENOUGH("2101", "商品库存不足"),
    ORDER_NOT_EXIST("2102", "订单不存在"),
    ORDER_STATUS_ERROR("2103", "订单状态不支持当前操作"),
    ORDER_NO_PERMISSION("2104", "无权操作该订单"),
    ORDER_CREATE_ERROR("2105", "下单失败，请稍后再试"),
    DELIVERY_FAIL("2106", "发货失败，请联系客服处理"),
    CODE_POOL_EMPTY("2107", "兑换码库存不足，发货失败"),
    AFTER_SALE_REPEAT("2108", "已有处理中的售后单，请勿重复申请"),
    AFTER_SALE_NOT_EXIST("2109", "售后单不存在"),
    COUPON_NOT_EXIST("2110", "优惠券不存在"),
    COUPON_NOT_AVAILABLE("2111", "优惠券不可用（已使用/过期/门槛不足）"),
    COUPON_REPEAT("2112", "已领取过该优惠券，请勿重复领取"),
    ADDRESS_NOT_EXIST("2113", "收货地址不存在"),
    ADDRESS_NOT_YOURS("2114", "收货地址不属于当前用户"),
    ADDRESS_LIMIT_EXCEED("2115", "收货地址数量已达上限"),
    ADDRESS_REQUIRED("2116", "实物商品下单需选择收货地址"),
    EMAIL_REQUIRED("2117", "邮件商品下单需填写收件邮箱"),
    MAIL_SEND_FAIL("2118", "邮件发送失败，请稍后重试或联系客服"),
    DOWNLOAD_TOKEN_INVALID("2119", "下载链接无效或已过期"),
    PRODUCT_NOT_IN_SALE_SCOPE("2120", "商品不在当前平台售卖范围"),
    AFTER_SALE_NOT_REFUNDABLE("2121", "该商品为虚拟商品，售出即消耗，不支持退款"),
    AFTER_SALE_EXPIRED("2122", "已超过退款时限"),
    AFTER_SALE_STATUS_ERROR("2123", "售后单状态不支持当前操作"),

    // 支付域错误码（2200 段）
    PAY_ORDER_NOT_EXIST("2201", "支付单不存在"),
    PAY_NOTIFY_INVALID("2202", "支付回调校验失败"),
    PAY_CHANNEL_NOT_SUPPORT("2203", "不支持的支付渠道"),

    // 管理端错误码（2300 段）
    ADMIN_OLD_PASSWORD_ERROR("2301", "原密码错误"),
    ADMIN_NEW_PASSWORD_ILLEGAL("2302", "新密码需 6-32 位且不能与原密码相同"),
    ADMIN_LAST_ACCOUNT("2303", "至少保留一个启用状态的管理账号，不允许停用"),

    // IM 域错误码（2400 段）：会话与成员校验统一文案，不泄露存在性
    IM_CONVERSATION_NOT_EXIST("2401", "会话不存在"),
    IM_NOT_MEMBER("2402", "会话不存在"),
    IM_FORBIDDEN("2403", "没有执行该操作的权限"),
    IM_FRIEND_SELF("2404", "不能添加自己为好友"),
    IM_FRIEND_EXISTS("2405", "好友关系已存在或申请处理中"),
    IM_FRIEND_NOT_EXIST("2406", "好友申请不存在或已处理"),
    IM_USER_NOT_EXIST("2407", "用户不存在"),
    IM_BOT_NOT_EXIST("2408", "Bot 不存在"),
    IM_BOT_TOKEN_INVALID("2409", "Bot 凭证无效"),
    IM_WS_TICKET_INVALID("2410", "连接凭证无效或已过期"),
    IM_SERVER_BUSY("2413", "服务繁忙，请稍后重试"),
    IM_CONNECTION_LIMIT("2414", "连接数已达上限"),
    IM_MESSAGE_EMPTY("2411", "消息内容不能为空"),
    IM_MESSAGE_TOO_LONG("2412", "消息内容过长"),
    IM_BINDING_EXISTS("2413", "该会话已绑定此 Bot"),
    IM_MEMBER_EXISTS("2414", "成员已在会话中"),
    ;

    private String code;
    private String info;

}
