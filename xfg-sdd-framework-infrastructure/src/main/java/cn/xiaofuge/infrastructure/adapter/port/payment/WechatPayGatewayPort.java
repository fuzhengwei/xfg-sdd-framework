package cn.xiaofuge.infrastructure.adapter.port.payment;

import cn.xiaofuge.domain.payment.adapter.port.IWechatPayGatewayPort;
import cn.xiaofuge.domain.payment.model.aggregate.PaymentOrderAggregate;
import cn.xiaofuge.domain.payment.model.entity.NotifyResultEntity;
import cn.xiaofuge.domain.payment.model.entity.RefundCommandEntity;
import cn.xiaofuge.domain.payment.model.entity.RefundResultEntity;
import cn.xiaofuge.infrastructure.gateway.payment.wechat.WechatPayChannelGateway;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 微信渠道网关端口实现（领域 port 只在 adapter/port 实现——同 repository 适配 dao）
 * <p>
 * 纯委托 WechatPayChannelGateway 封装的微信支付 V3 能力，不含业务逻辑；
 * 激活条件 trade.pay.channel=wechat（与领域策略、网关同条件装配）。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "trade.pay.channel", havingValue = "wechat")
public class WechatPayGatewayPort implements IWechatPayGatewayPort {

    @Resource
    private WechatPayChannelGateway wechatPayChannelGateway;

    @Override
    public String prepay(PaymentOrderAggregate paymentOrder) {
        return wechatPayChannelGateway.prepay(paymentOrder);
    }

    @Override
    public NotifyResultEntity parseNotify(String payload, Map<String, String> headers) {
        return wechatPayChannelGateway.parseNotify(payload, headers);
    }


    @Override
    public RefundResultEntity refund(RefundCommandEntity refundCommand) {
        return wechatPayChannelGateway.refund(refundCommand);
    }

    @Override
    public cn.xiaofuge.domain.payment.model.entity.RefundNotifyEntity parseRefundNotify(
            String payload, Map<String, String> headers) {
        return wechatPayChannelGateway.parseRefundNotify(payload, headers);
    }

    @Override
    public NotifyResultEntity queryTradeStatus(String outTradeNo) {
        return wechatPayChannelGateway.queryTradeStatus(outTradeNo);
    }
}
