package cn.xiaofuge.cases.trade.createorder.node;

import jakarta.annotation.Resource;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import cn.xiaofuge.cases.trade.createorder.AbstractTradeOrderCaseSupport;
import jakarta.annotation.Resource;
import cn.xiaofuge.domain.trade.model.valobj.OrderCreatedValObj;
import jakarta.annotation.Resource;
import cn.xiaofuge.cases.trade.createorder.factory.DefaultTradeOrderCaseFactory;
import jakarta.annotation.Resource;
import cn.xiaofuge.domain.payment.model.aggregate.PaymentOrderAggregate;
import jakarta.annotation.Resource;
import cn.xiaofuge.domain.trade.model.entity.CreateOrderCommandEntity;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 创建支付单节点（payment 域）—— 统一支付单 + 渠道预支付，流程终点
 */
@Slf4j
@Service("tradeCreatePayOrderNode")
public class CreatePayOrderNode extends AbstractTradeOrderCaseSupport {

    /** 收银渠道（config/payment.yml 提供，默认 mock） */
    @Value("${trade.pay.channel:mock}")
    private String payChannel;

    @Override
    protected OrderCreatedValObj doApply(CreateOrderCommandEntity requestParameter,
                                              DefaultTradeOrderCaseFactory.DynamicContext dynamicContext) throws Exception {
        var order = dynamicContext.getOrder();
        PaymentOrderAggregate paymentOrder = paymentService.createPaymentOrder(
                order.getOrderNo(),
                order.getUserId(),
                order.getAmount().getPayPrice(),
                payChannel);
        dynamicContext.setPaymentOrder(paymentOrder);
        log.info("交易下单-支付单创建成功. orderNo={} prepayInfo={}", order.getOrderNo(), paymentOrder.getPrepayInfo());

        // 流程终点：组装跨域结果（trade 订单 + payment 预支付参数）
        return OrderCreatedValObj.builder()
                .orderId(order.getId())
                .orderNo(order.getOrderNo())
                .payPrice(order.getAmount().getPayPrice())
                .merchantOrderId(paymentOrder.getMerchantOrderId())
                .channelCode(paymentOrder.getChannelCode())
                .prepayInfo(paymentOrder.getPrepayInfo())
                .build();
    }

    @Override
    public StrategyHandler<CreateOrderCommandEntity, DefaultTradeOrderCaseFactory.DynamicContext, OrderCreatedValObj> get(
            CreateOrderCommandEntity requestParameter, DefaultTradeOrderCaseFactory.DynamicContext dynamicContext) {
        // 结束节点返回 defaultStrategyHandler（流程终止）
        return defaultStrategyHandler;
    }

}
