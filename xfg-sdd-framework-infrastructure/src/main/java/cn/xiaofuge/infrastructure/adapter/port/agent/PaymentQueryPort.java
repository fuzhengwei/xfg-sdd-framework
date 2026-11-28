package cn.xiaofuge.infrastructure.adapter.port.agent;

import cn.xiaofuge.domain.agent.adapter.port.IPaymentQueryPort;
import cn.xiaofuge.domain.agent.model.entity.PaymentViewEntity;
import cn.xiaofuge.domain.payment.adapter.repository.IPaymentOrderRepository;
import cn.xiaofuge.domain.payment.model.aggregate.PaymentOrderAggregate;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

/**
 * 支付查询 Port 实现（agent 域客服工具 → payment 域仓储）
 * <p>
 * 委托 payment 域仓储接口查询并转换为 agent 域视图实体；
 * 归属校验由调用方（先查订单归属取 merchantOrderId）保证。
 */
@Component
public class PaymentQueryPort implements IPaymentQueryPort {

    @Resource
    private IPaymentOrderRepository paymentOrderRepository;

    @Override
    public PaymentViewEntity queryByMerchantOrderId(String merchantOrderId) {
        PaymentOrderAggregate payment = paymentOrderRepository.queryByMerchantOrderId(merchantOrderId);
        if (null == payment) {
            return null;
        }
        return PaymentViewEntity.builder()
                .merchantOrderId(payment.getMerchantOrderId())
                .statusDesc(payment.getStatus() == null ? "未知" : payment.getStatus().getDesc())
                .channelCode(payment.getChannelCode())
                .amount(payment.getAmount())
                .payTime(payment.getPayTime())
                .build();
    }

}
