package cn.xiaofuge.cases.trade.paynotify;

import cn.bugstack.wrench.design.framework.tree.AbstractMultiThreadStrategyRouter;
import cn.xiaofuge.cases.trade.paynotify.factory.DefaultPayNotifyCaseFactory;
import cn.xiaofuge.domain.payment.model.entity.PayNotifyCommandEntity;
import cn.xiaofuge.domain.payment.service.IPaymentService;
import cn.xiaofuge.domain.trade.service.IOrderService;
import jakarta.annotation.Resource;

/**
 * 支付回调用例节点抽象骨架（wrench 策略树编排）
 * <p>
 * 免登录入口：渠道回调经验签解析 → 支付单幂等流转 → 订单状态机流转 → 触发发货。
 */
public abstract class AbstractPayNotifyCaseSupport extends
        AbstractMultiThreadStrategyRouter<PayNotifyCommandEntity, DefaultPayNotifyCaseFactory.DynamicContext, cn.xiaofuge.domain.payment.model.entity.NotifyResultEntity> {

    /** 支付领域服务（验签解析/支付单流转，payment 域） */
    @Resource
    protected IPaymentService paymentService;

    /** 订单领域服务（支付状态流转，trade 域） */
    @Resource
    protected IOrderService orderService;

    @Override
    protected void multiThread(PayNotifyCommandEntity requestParameter,
                               DefaultPayNotifyCaseFactory.DynamicContext dynamicContext) {
        // 本用例为串行编排，无并行分支
    }

}
