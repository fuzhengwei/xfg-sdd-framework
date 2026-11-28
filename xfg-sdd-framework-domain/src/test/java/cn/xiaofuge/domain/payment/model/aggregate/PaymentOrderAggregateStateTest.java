package cn.xiaofuge.domain.payment.model.aggregate;

import cn.xiaofuge.domain.payment.model.valobj.PaymentStatusEnumVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 支付单聚合根状态机单测（纯领域，不依赖 Spring）
 */
class PaymentOrderAggregateStateTest {

    private PaymentOrderAggregate paymentOrder(PaymentStatusEnumVO status) {
        return PaymentOrderAggregate.builder()
                .merchantOrderId("T-TEST-001")
                .amount(9900)
                .channelCode("mock")
                .status(status)
                .build();
    }

    @Test
    @DisplayName("WAITING → SUCCESS：首次流转生效并回写渠道交易号")
    void success_firstTime_changed() {
        PaymentOrderAggregate o = paymentOrder(PaymentStatusEnumVO.WAITING);
        assertTrue(o.success("CHN-2026-001"));
        assertEquals(PaymentStatusEnumVO.SUCCESS, o.getStatus());
        assertEquals("CHN-2026-001", o.getChannelTradeNo());
    }

    @Test
    @DisplayName("重复回调：幂等跳过返回 false，渠道交易号不被覆盖")
    void success_repeat_idempotent() {
        PaymentOrderAggregate o = paymentOrder(PaymentStatusEnumVO.WAITING);
        assertTrue(o.success("CHN-2026-001"));
        assertFalse(o.success("CHN-2026-002"));
        assertEquals("CHN-2026-001", o.getChannelTradeNo());
    }

    @Test
    @DisplayName("非 WAITING 状态（CLOSED）：支付流转拒绝")
    void success_afterClosed_rejected() {
        assertFalse(paymentOrder(PaymentStatusEnumVO.CLOSED).success("CHN-2026-001"));
    }

    @Test
    @DisplayName("已退款订单重复回调：幂等跳过")
    void success_afterRefund_rejected() {
        assertFalse(paymentOrder(PaymentStatusEnumVO.REFUND).success("CHN-2026-001"));
    }

}
