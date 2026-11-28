package cn.xiaofuge.domain.payment.model.valobj;

/**
 * 支付渠道值对象（渠道网关路由核心，对齐 ruoyi PayChannelEnum 思路）
 */
public enum PaymentChannelEnumVO {

    MOCK("mock", "模拟支付（联调兜底）"),
    WECHAT("wechat", "微信支付 V3"),
    ALIPAY("alipay", "支付宝开放平台");

    private final String code;
    private final String desc;

    PaymentChannelEnumVO(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    /**
     * 静态路由：code → 枚举；未匹配返回 null（由调用方转为非法参数异常）
     */
    public static PaymentChannelEnumVO matches(String code) {
        for (PaymentChannelEnumVO channel : values()) {
            if (channel.code.equals(code)) {
                return channel;
            }
        }
        return null;
    }

}
