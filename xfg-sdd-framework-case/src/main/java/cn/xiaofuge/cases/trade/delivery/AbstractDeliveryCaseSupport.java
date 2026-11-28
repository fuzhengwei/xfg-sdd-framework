package cn.xiaofuge.cases.trade.delivery;

import cn.bugstack.wrench.design.framework.tree.AbstractMultiThreadStrategyRouter;
import cn.xiaofuge.cases.trade.delivery.factory.DefaultDeliveryCaseFactory;
import cn.xiaofuge.domain.trade.model.entity.DeliveryCommandEntity;
import cn.xiaofuge.domain.trade.model.entity.DeliveryRecordEntity;
import cn.xiaofuge.domain.trade.service.IDeliveryService;
import cn.xiaofuge.domain.trade.service.IOrderService;
import jakarta.annotation.Resource;

/**
 * 发货用例节点抽象骨架（wrench 策略树编排）
 * <p>
 * 支付回调树末端触发与管理侧手动补发共用一棵树，
 * 策略路由（按 deliveryType）沉淀在 trade 域 DeliveryService。
 */
public abstract class AbstractDeliveryCaseSupport extends
        AbstractMultiThreadStrategyRouter<DeliveryCommandEntity, DefaultDeliveryCaseFactory.DynamicContext, DeliveryRecordEntity> {

    /** 订单领域服务（装载/状态机流转，trade 域） */
    @Resource
    protected IOrderService orderService;

    /** 发货领域服务（策略路由执行，trade 域） */
    @Resource
    protected IDeliveryService deliveryService;

    @Override
    protected void multiThread(DeliveryCommandEntity requestParameter,
                               DefaultDeliveryCaseFactory.DynamicContext dynamicContext) {
        // 本用例为串行编排，无并行分支
    }

}
