package cn.xiaofuge.infrastructure.gateway.payment.mock;

import cn.xiaofuge.domain.payment.model.aggregate.PaymentOrderAggregate;
import cn.xiaofuge.domain.payment.model.entity.NotifyResultEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Mock 支付渠道网关（联调用，恒常驻兜底）
 * <p>
 * prepay 产出 mockPayNo（商户单号派生）；回调报文即 mockPayNo 本身，
 * 解析成功即视为支付成功——供全链路联调。
 */
@Slf4j
@Component
public class MockPayChannelGateway {

    private static final String MOCK_PAY_NO_PREFIX = "MOCKPAY-";

    public String prepay(PaymentOrderAggregate paymentOrder) {
        String mockPayNo = MOCK_PAY_NO_PREFIX + paymentOrder.getMerchantOrderId();
        log.info("[Mock 支付] 预支付完成. merchantOrderId={} mockPayNo={}",
                paymentOrder.getMerchantOrderId(), mockPayNo);
        return mockPayNo;
    }

    public NotifyResultEntity parseNotify(String payload) {
        // Mock 回调报文即 mockPayNo；前缀校验替代验签
        if (payload == null || !payload.startsWith(MOCK_PAY_NO_PREFIX)) {
            throw new IllegalArgumentException("Mock 回调报文非法: " + payload);
        }
        String merchantOrderId = payload.substring(MOCK_PAY_NO_PREFIX.length());
        return NotifyResultEntity.builder()
                .channelCode("mock")
                .merchantOrderId(merchantOrderId)
                .channelTradeNo(payload)
                .success(true)
                .build();
    }

}
