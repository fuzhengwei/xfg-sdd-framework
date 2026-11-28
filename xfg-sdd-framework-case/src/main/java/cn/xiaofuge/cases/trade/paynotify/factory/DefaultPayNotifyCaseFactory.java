package cn.xiaofuge.cases.trade.paynotify.factory;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.xiaofuge.cases.trade.paynotify.node.PayNotifyRootNode;
import cn.xiaofuge.domain.payment.model.aggregate.PaymentOrderAggregate;
import cn.xiaofuge.domain.payment.model.entity.NotifyResultEntity;
import cn.xiaofuge.domain.payment.model.entity.PayNotifyCommandEntity;
import cn.xiaofuge.domain.trade.model.aggregate.OrderAggregate;
import jakarta.annotation.Resource;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 支付回调用例流程工厂
 * <p>
 * 流程：RootNode(验签解析) → UpdatePayOrderNode → UpdateOrderPaidNode → DispatchDeliveryNode
 */
@Service
public class DefaultPayNotifyCaseFactory {

    @Resource(name = "payNotifyRootNode")
    private PayNotifyRootNode rootNode;

    /**
     * 获取流程处理器（根节点）
     */
    public StrategyHandler<PayNotifyCommandEntity, DynamicContext, NotifyResultEntity> strategyHandler() {
        return rootNode;
    }

    /**
     * 动态上下文：承载流程执行中的跨域中间产物
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode(callSuper = false)
    public static class DynamicContext extends cn.bugstack.wrench.design.framework.tree.DynamicContext {

        /** 回调解析结果（RootNode 产出，payment 域） */
        private NotifyResultEntity notifyResult;

        /** 已流转支付单（UpdatePayOrderNode 产出，payment 域） */
        private PaymentOrderAggregate paymentOrder;

        /** 已流转订单（UpdateOrderPaidNode 产出，trade 域） */
        private OrderAggregate order;

    }

}
