package cn.xiaofuge.domain.payment.service.pay.channel.impl;

import cn.xiaofuge.domain.payment.adapter.port.IMockPayGatewayPort;
import cn.xiaofuge.domain.payment.model.aggregate.PaymentOrderAggregate;
import cn.xiaofuge.domain.payment.model.entity.NotifyResultEntity;
import cn.xiaofuge.domain.payment.model.entity.RefundCommandEntity;
import cn.xiaofuge.domain.payment.model.entity.RefundResultEntity;
import cn.xiaofuge.domain.payment.model.valobj.PaymentChannelEnumVO;
import cn.xiaofuge.domain.payment.service.pay.channel.IPayChannelStrategy;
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
    public NotifyResultEntity queryTradeStatus(String outTradeNo) {
        // Mock 渠道无外部交易可查（支付闭环走 mock-pay 接口），返回 null 表示不支持
        return null;
    }
}
