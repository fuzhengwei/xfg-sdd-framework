package cn.xiaofuge.domain.trade.model.valobj;

/**
 * 售后单状态值对象（仅退款场景）
 * <p>
 * APPLY：申请中（case 编排渠道退款中）；PROCESSING：退款中（渠道异步终态未达，等退款回调推进）；
 * SUCCESS：已退款；FAILED：退款失败（可重新申请）；
 * REJECT：已拒绝（预留人工审核位，当前自动同意直达退款）。
 */
public enum AftersaleStatusEnumVO {

    APPLY(10, "申请中"),
    PROCESSING(15, "退款中"),
    SUCCESS(20, "已退款"),
    FAILED(30, "退款失败"),
    REJECT(40, "已拒绝");

    private final int code;
    private final String desc;

    AftersaleStatusEnumVO(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public int getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public static AftersaleStatusEnumVO valueOfCode(int code) {
        for (AftersaleStatusEnumVO status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return null;
    }

}
