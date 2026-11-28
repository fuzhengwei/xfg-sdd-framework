package cn.xiaofuge.cases.trade.paynotify.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.xiaofuge.cases.trade.paynotify.AbstractPayNotifyCaseSupport;
import cn.xiaofuge.cases.trade.paynotify.factory.DefaultPayNotifyCaseFactory;
import cn.xiaofuge.domain.payment.model.entity.NotifyResultEntity;
import cn.xiaofuge.domain.payment.model.entity.PayNotifyCommandEntity;
import cn.xiaofuge.domain.trade.model.aggregate.OrderAggregate;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 订单支付流转节点（trade 域）—— CREATED → PAID（聚合根幂等断言挡重复回调）
 */
@Slf4j
@Service("payNotifyUpdateOrderPaidNode")
public class UpdateOrderPaidNode extends AbstractPayNotifyCaseSupport {

    @Resource(name = "payNotifyPublishPaySuccessEventNode")
    private PublishPaySuccessEventNode publishPaySuccessEventNode;

    @Override
    protected NotifyResultEntity doApply(PayNotifyCommandEntity requestParameter,
                                         DefaultPayNotifyCaseFactory.DynamicContext dynamicContext) throws Exception {
        var notify = dynamicContext.getNotifyResult();
        var paymentOrder = dynamicContext.getPaymentOrder();

        OrderAggregate order = orderService.markOrderPaid(
                paymentOrder.getMerchantOrderId(),
                paymentOrder.getChannelCode(),
                paymentOrder.getMerchantOrderId(),
                "CHANNEL:" + paymentOrder.getChannelCode());
        dynamicContext.setOrder(order);
        log.info("支付回调-订单流转完成. orderNo={} status={}", order.getOrderNo(), order.getStatus().getDesc());

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<PayNotifyCommandEntity, DefaultPayNotifyCaseFactory.DynamicContext, NotifyResultEntity> get(
            PayNotifyCommandEntity requestParameter, DefaultPayNotifyCaseFactory.DynamicContext dynamicContext) {
        return publishPaySuccessEventNode;
    }

}
