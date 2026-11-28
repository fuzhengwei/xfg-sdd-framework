package cn.xiaofuge.cases.trade.createorder.factory;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.xiaofuge.domain.trade.model.valobj.OrderCreatedValObj;
import cn.xiaofuge.cases.trade.createorder.node.RootNode;
import cn.xiaofuge.domain.payment.model.aggregate.PaymentOrderAggregate;
import cn.xiaofuge.domain.product.model.entity.SkuEntity;
import cn.xiaofuge.domain.trade.model.aggregate.OrderAggregate;
import cn.xiaofuge.domain.trade.model.valobj.OrderAmountValObj;
import jakarta.annotation.Resource;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 交易下单用例流程工厂
 * <p>
 * 流程：RootNode → CheckProductNode → CheckStockNode → CalculatePriceNode
 *       → CreateOrderNode → CreatePayOrderNode
 */
@Service
public class DefaultTradeOrderCaseFactory {

    @Resource(name = "tradeCreateRootNode")
    private RootNode rootNode;

    /**
     * 获取流程处理器（根节点）
     */
    public StrategyHandler<cn.xiaofuge.domain.trade.model.entity.CreateOrderCommandEntity, DynamicContext, OrderCreatedValObj> strategyHandler() {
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

        /** 可售 SKU 快照（CheckProductNode 产出，product 域） */
        private SkuEntity sku;

        /** 金额三元组（CalculatePriceNode 价格责任链产出，trade 域） */
        private OrderAmountValObj amount;

        /** 已创建订单聚合（CreateOrderNode 产出，trade 域） */
        private OrderAggregate order;

        /** 已创建支付单（CreatePayOrderNode 产出，payment 域） */
        private PaymentOrderAggregate paymentOrder;

        /** 补偿标记：Redis 库存已预扣（异常补偿判断依据） */
        private boolean stockPreDeducted;

        /** 补偿标记：订单已落库（异常补偿判断依据） */
        private boolean orderCreated;

    }

}
