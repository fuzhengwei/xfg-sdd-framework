package cn.xiaofuge.domain.payment.service.pay.channel.impl;

import cn.xiaofuge.domain.payment.adapter.port.ILtzfPayGatewayPort;
import cn.xiaofuge.domain.payment.model.aggregate.PaymentOrderAggregate;
import cn.xiaofuge.domain.payment.model.entity.NotifyResultEntity;
import cn.xiaofuge.domain.payment.model.entity.RefundCommandEntity;
import cn.xiaofuge.domain.payment.model.entity.RefundNotifyEntity;
import cn.xiaofuge.domain.payment.model.entity.RefundResultEntity;
import cn.xiaofuge.domain.payment.model.valobj.PaymentChannelEnumVO;
import cn.xiaofuge.domain.payment.service.pay.channel.IPayChannelStrategy;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 蓝兔支付渠道策略
 * <p>
 * 领域策略接口 IPayChannelStrategy 的蓝兔支付实现，经 ILtzfPayGatewayPort
 * 触达 infrastructure 封装的 ltzf-sdk-java 聚合收银能力（微信/支付宝扫码）；
 * 激活条件 trade.pay.channel=ltzf（渠道策略配置化，未激活不装配）。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "trade.pay.channel", havingValue = "ltzf")
public class LtzfPayChannelStrategy implements IPayChannelStrategy {

    @Resource
    private ILtzfPayGatewayPort ltzfPayGatewayPort;

    @Override
    public PaymentChannelEnumVO channel() {
        return PaymentChannelEnumVO.LTZF;
    }

    @Override
    public String prepay(PaymentOrderAggregate paymentOrder) {
        return ltzfPayGatewayPort.prepay(paymentOrder);
    }

    @Override
    public NotifyResultEntity parseNotify(String payload, Map<String, String> headers) {
        return ltzfPayGatewayPort.parseNotify(payload);
    }

    @Override
    public RefundResultEntity refund(RefundCommandEntity refundCommand) {
        return ltzfPayGatewayPort.refund(refundCommand);
    }

    @Override
    public RefundNotifyEntity parseRefundNotify(String payload, Map<String, String> headers) {
        return ltzfPayGatewayPort.parseRefundNotify(payload);
    }

    @Override
    public NotifyResultEntity queryTradeStatus(String outTradeNo) {
        return ltzfPayGatewayPort.queryTradeStatus(outTradeNo);
    }
}
