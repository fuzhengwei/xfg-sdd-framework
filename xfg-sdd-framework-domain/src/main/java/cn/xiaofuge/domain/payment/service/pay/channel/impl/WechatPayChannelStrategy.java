package cn.xiaofuge.domain.payment.service.pay.channel.impl;

import cn.xiaofuge.domain.payment.adapter.port.IWechatPayGatewayPort;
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
 * 微信渠道策略
 * <p>
 * 领域策略接口 IPayChannelStrategy 的微信实现，经 IWechatPayGatewayPort
 * 触达 infrastructure 封装的微信支付 V3 能力；
 * 激活条件 trade.pay.channel=wechat（渠道策略配置化，未激活不装配）。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "trade.pay.channel", havingValue = "wechat")
public class WechatPayChannelStrategy implements IPayChannelStrategy {

    @Resource
    private IWechatPayGatewayPort wechatPayGatewayPort;

    @Override
    public PaymentChannelEnumVO channel() {
        return PaymentChannelEnumVO.WECHAT;
    }

    @Override
    public String prepay(PaymentOrderAggregate paymentOrder) {
        return wechatPayGatewayPort.prepay(paymentOrder);
    }

    @Override
    public NotifyResultEntity parseNotify(String payload, Map<String, String> headers) {
        return wechatPayGatewayPort.parseNotify(payload, headers);
    }


    @Override
    public RefundResultEntity refund(RefundCommandEntity refundCommand) {
        return wechatPayGatewayPort.refund(refundCommand);
    }

    @Override
    public RefundNotifyEntity parseRefundNotify(String payload, Map<String, String> headers) {
        return wechatPayGatewayPort.parseRefundNotify(payload, headers);
    }

    @Override
    public NotifyResultEntity queryTradeStatus(String outTradeNo) {
        return wechatPayGatewayPort.queryTradeStatus(outTradeNo);
    }
}
