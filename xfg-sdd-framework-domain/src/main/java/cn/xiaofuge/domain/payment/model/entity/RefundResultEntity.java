package cn.xiaofuge.domain.payment.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 退款结果实体（渠道退款出参）
 * <p>
 * success=false 时 errorMessage 携带渠道失败原因；渠道退款为异步终态时
 * （微信退款需退款回调确认）当前实现按同步受理成功判定，终态以渠道侧为准。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RefundResultEntity {

    /** 渠道编码 */
    private String channelCode;

    /** 商户退款单号（透传指令） */
    private String outRefundNo;

    /** 渠道退款单号 */
    private String channelRefundNo;

    /** 退款受理结果 */
    private boolean success;

    /** 失败原因（success=false 时有值） */
    private String errorMessage;

}
