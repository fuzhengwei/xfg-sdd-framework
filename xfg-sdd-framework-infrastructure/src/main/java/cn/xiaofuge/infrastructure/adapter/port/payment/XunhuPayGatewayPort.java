package cn.xiaofuge.infrastructure.adapter.port.payment;

import cn.xiaofuge.domain.payment.adapter.port.IXunhuPayGatewayPort;
import cn.xiaofuge.domain.payment.model.aggregate.PaymentOrderAggregate;
import cn.xiaofuge.domain.payment.model.entity.NotifyResultEntity;
import cn.xiaofuge.infrastructure.gateway.payment.xunhupay.XunhuPayChannelGateway;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 虎皮椒渠道网关端口实现（领域 port 只在 adapter/port 实现——同 repository 适配 dao）
 * <p>
 * 纯委托 XunhuPayChannelGateway 封装的虎皮椒 V3 HTTP 协议收银能力，不含业务逻辑；
 * 激活条件 trade.pay.channel=xunhupay（与领域策略、网关同条件装配）。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "trade.pay.channel", havingValue = "xunhupay")
public class XunhuPayGatewayPort implements IXunhuPayGatewayPort {

    @Resource
    private XunhuPayChannelGateway xunhuPayChannelGateway;

    @Override
    public String prepay(PaymentOrderAggregate paymentOrder) {
        return xunhuPayChannelGateway.prepay(paymentOrder);
    }

    @Override
    public String payUrl(PaymentOrderAggregate paymentOrder) {
        return xunhuPayChannelGateway.payUrl(paymentOrder);
    }

    @Override
    public NotifyResultEntity parseNotify(String payload) {
        return xunhuPayChannelGateway.parseNotify(payload);
    }
}
