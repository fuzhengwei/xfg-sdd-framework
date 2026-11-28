package cn.xiaofuge.cases.trade.paynotify.node;

import jakarta.annotation.Resource;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import cn.xiaofuge.cases.trade.paynotify.AbstractPayNotifyCaseSupport;
import jakarta.annotation.Resource;
import cn.xiaofuge.cases.trade.paynotify.factory.DefaultPayNotifyCaseFactory;
import jakarta.annotation.Resource;
import cn.xiaofuge.domain.payment.model.aggregate.PaymentOrderAggregate;
import jakarta.annotation.Resource;
import cn.xiaofuge.domain.payment.model.entity.NotifyResultEntity;
import jakarta.annotation.Resource;
import cn.xiaofuge.domain.payment.model.entity.PayNotifyCommandEntity;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 支付单流转节点（payment 域）—— WAITING → SUCCESS（聚合根幂等断言 + 仓储条件更新双保险）
 */
@Slf4j
@Service("payNotifyUpdatePayOrderNode")
public class UpdatePayOrderNode extends AbstractPayNotifyCaseSupport {

    @Resource(name = "payNotifyUpdateOrderPaidNode")
    private UpdateOrderPaidNode updateOrderPaidNode;

    @Override
    protected NotifyResultEntity doApply(PayNotifyCommandEntity requestParameter,
                                         DefaultPayNotifyCaseFactory.DynamicContext dynamicContext) throws Exception {
        NotifyResultEntity notify = dynamicContext.getNotifyResult();
        PaymentOrderAggregate paymentOrder = paymentService.markPaymentSuccess(
                notify.getMerchantOrderId(), notify.getChannelTradeNo());
        dynamicContext.setPaymentOrder(paymentOrder);
        log.info("支付回调-支付单流转完成. merchantOrderId={}", notify.getMerchantOrderId());

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<PayNotifyCommandEntity, DefaultPayNotifyCaseFactory.DynamicContext, NotifyResultEntity> get(
            PayNotifyCommandEntity requestParameter, DefaultPayNotifyCaseFactory.DynamicContext dynamicContext) {
        return updateOrderPaidNode;
    }

}
