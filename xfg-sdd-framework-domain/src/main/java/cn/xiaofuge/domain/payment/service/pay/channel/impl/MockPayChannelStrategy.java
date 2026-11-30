package cn.xiaofuge.domain.payment.service.pay.channel.impl;

import cn.xiaofuge.domain.payment.adapter.port.IMockPayGatewayPort;
import cn.xiaofuge.domain.payment.adapter.repository.IPaymentOrderRepository;
import cn.xiaofuge.domain.payment.model.aggregate.PaymentOrderAggregate;
import cn.xiaofuge.domain.payment.model.entity.NotifyResultEntity;
import cn.xiaofuge.domain.payment.model.entity.RefundCommandEntity;
import cn.xiaofuge.domain.payment.model.entity.RefundNotifyEntity;
import cn.xiaofuge.domain.payment.model.entity.RefundResultEntity;
import cn.xiaofuge.domain.payment.model.valobj.PaymentChannelEnumVO;
import cn.xiaofuge.domain.payment.model.valobj.PaymentStatusEnumVO;
import cn.xiaofuge.domain.payment.service.pay.channel.IPayChannelStrategy;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Mock 渠道策略（联调常驻兜底）
 * <p>
 * 领域策略接口 IPayChannelStrategy 的 Mock 实现，经 IMockPayGatewayPort
 * 触达 infrastructure 封装的联调协议；未配置真实渠道的环境（dev/test）
 * 由领域服务路由回落至此。
 */
@Slf4j
@Component
public class MockPayChannelStrategy implements IPayChannelStrategy {

    @Resource
    private IMockPayGatewayPort mockPayGatewayPort;

    @Resource
    private IPaymentOrderRepository paymentOrderRepository;

    @Override
    public PaymentChannelEnumVO channel() {
        return PaymentChannelEnumVO.MOCK;
    }

    @Override
    public String prepay(PaymentOrderAggregate paymentOrder) {
        return mockPayGatewayPort.prepay(paymentOrder);
    }

    @Override
    public NotifyResultEntity parseNotify(String payload, Map<String, String> headers) {
        return mockPayGatewayPort.parseNotify(payload);
    }


    @Override
    public RefundResultEntity refund(RefundCommandEntity refundCommand) {
        return mockPayGatewayPort.refund(refundCommand);
    }

    @Override
    public RefundNotifyEntity parseRefundNotify(String payload, Map<String, String> headers) {
        // Mock 退款为同步即时终态，无异步退款回调
        throw new AppException(ResponseCode.PAY_CHANNEL_NOT_SUPPORT.getCode(), "该渠道无退款异步通知");
    }

    @Override
    public NotifyResultEntity queryTradeStatus(String outTradeNo) {
        // Mock 渠道无外部交易可查，改为查本地支付单状态：
        // 补偿「mock-pay 已成功但回调树中断」的场景（幂等可重入）；支付单不存在返回 null 表示不支持
        PaymentOrderAggregate payOrder = paymentOrderRepository.queryByMerchantOrderId(outTradeNo);
        if (payOrder == null) {
            return null;
        }
        return NotifyResultEntity.builder()
                .channelCode(PaymentChannelEnumVO.MOCK.getCode())
                .merchantOrderId(payOrder.getMerchantOrderId())
                .channelTradeNo(payOrder.getChannelTradeNo())
                .success(payOrder.getStatus() == PaymentStatusEnumVO.SUCCESS)
                .build();
    }
}
