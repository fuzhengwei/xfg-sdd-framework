package cn.xiaofuge.cases.trade.delivery.factory;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.xiaofuge.cases.trade.delivery.node.DeliveryRootNode;
import cn.xiaofuge.domain.trade.model.aggregate.OrderAggregate;
import cn.xiaofuge.domain.trade.model.entity.DeliveryCommandEntity;
import cn.xiaofuge.domain.trade.model.entity.DeliveryRecordEntity;
import jakarta.annotation.Resource;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 发货用例流程工厂
 * <p>
 * 流程：RootNode → LoadOrderNode → ExecuteDeliveryNode → RecordDeliveryNode
 */
@Service
public class DefaultDeliveryCaseFactory {

    @Resource(name = "tradeDeliveryRootNode")
    private DeliveryRootNode rootNode;

    /**
     * 获取流程处理器（根节点）
     */
    public StrategyHandler<DeliveryCommandEntity, DynamicContext, DeliveryRecordEntity> strategyHandler() {
        return rootNode;
    }

    /**
     * 动态上下文：承载流程执行中的中间产物
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode(callSuper = false)
    public static class DynamicContext extends cn.bugstack.wrench.design.framework.tree.DynamicContext {

        /** 已装载订单聚合（LoadOrderNode 产出） */
        private OrderAggregate order;

        /** 发货记录（ExecuteDeliveryNode 产出） */
        private DeliveryRecordEntity record;

    }

}
