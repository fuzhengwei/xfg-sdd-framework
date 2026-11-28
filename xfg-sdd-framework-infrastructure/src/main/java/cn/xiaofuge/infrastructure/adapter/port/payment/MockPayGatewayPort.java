package cn.xiaofuge.infrastructure.adapter.port.payment;

import cn.xiaofuge.domain.payment.adapter.port.IMockPayGatewayPort;
import cn.xiaofuge.domain.payment.model.aggregate.PaymentOrderAggregate;
import cn.xiaofuge.domain.payment.model.entity.NotifyResultEntity;
import cn.xiaofuge.domain.payment.model.entity.RefundCommandEntity;
import cn.xiaofuge.domain.payment.model.entity.RefundResultEntity;
import cn.xiaofuge.infrastructure.gateway.payment.mock.MockPayChannelGateway;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Mock 渠道网关端口实现（领域 port 只在 adapter/port 实现——同 repository 适配 dao）
 * <p>
 * 纯委托 MockPayChannelGateway 封装的联调协议，不含业务逻辑。
 */
@Slf4j
@Component
public class MockPayGatewayPort implements IMockPayGatewayPort {

    @Resource
    private MockPayChannelGateway mockPayChannelGateway;

    @Override
    public String prepay(PaymentOrderAggregate paymentOrder) {
        return mockPayChannelGateway.prepay(paymentOrder);
    }

    @Override
    public NotifyResultEntity parseNotify(String payload) {
        return mockPayChannelGateway.parseNotify(payload);
    }


    @Override
    public RefundResultEntity refund(RefundCommandEntity refundCommand) {
        return mockPayChannelGateway.refund(refundCommand);
    }
}
