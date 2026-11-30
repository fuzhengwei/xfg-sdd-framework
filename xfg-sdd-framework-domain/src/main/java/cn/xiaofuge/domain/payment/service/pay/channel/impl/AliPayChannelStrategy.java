package cn.xiaofuge.domain.payment.service.pay.channel.impl;

import cn.xiaofuge.domain.payment.adapter.port.IAliPayGatewayPort;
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
 * 支付宝渠道策略
 * <p>
 * 领域策略接口 IPayChannelStrategy 的支付宝实现，经 IAliPayGatewayPort
 * 触达 infrastructure 封装的支付宝开放平台能力；
 * 激活条件 trade.pay.channel=alipay（渠道策略配置化，未激活不装配）。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "trade.pay.channel", havingValue = "alipay")
public class AliPayChannelStrategy implements IPayChannelStrategy {

    @Resource
    private IAliPayGatewayPort aliPayGatewayPort;

    @Override
    public PaymentChannelEnumVO channel() {
        return PaymentChannelEnumVO.ALIPAY;
    }

    @Override
    public String prepay(PaymentOrderAggregate paymentOrder) {
        return aliPayGatewayPort.prepay(paymentOrder);
    }

    @Override
    public String payUrl(PaymentOrderAggregate paymentOrder) {
        return aliPayGatewayPort.prepayPageUrl(paymentOrder);
    }

    @Override
    public NotifyResultEntity parseNotify(String payload, Map<String, String> headers) {
        return aliPayGatewayPort.parseNotify(payload);
    }


    @Override
    public RefundResultEntity refund(RefundCommandEntity refundCommand) {
        return aliPayGatewayPort.refund(refundCommand);
    }

    @Override
    public RefundNotifyEntity parseRefundNotify(String payload, Map<String, String> headers) {
        // 支付宝退款为同步受理（alipay.trade.refund 响应即终态），无异步退款回调
        throw new cn.xiaofuge.types.exception.AppException(
                cn.xiaofuge.types.enums.ResponseCode.PAY_CHANNEL_NOT_SUPPORT.getCode(), "该渠道无退款异步通知");
    }

    @Override
    public NotifyResultEntity queryTradeStatus(String outTradeNo) {
        return aliPayGatewayPort.queryTradeStatus(outTradeNo);
    }
}
