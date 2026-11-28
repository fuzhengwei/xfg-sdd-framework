package cn.xiaofuge.cases.trade.delivery.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.xiaofuge.cases.trade.delivery.AbstractDeliveryCaseSupport;
import cn.xiaofuge.cases.trade.delivery.factory.DefaultDeliveryCaseFactory;
import cn.xiaofuge.domain.trade.adapter.repository.IOrderRepository;
import cn.xiaofuge.domain.trade.model.aggregate.OrderAggregate;
import cn.xiaofuge.domain.trade.model.entity.DeliveryCommandEntity;
import cn.xiaofuge.domain.trade.model.entity.DeliveryRecordEntity;
import cn.xiaofuge.domain.trade.model.entity.OrderLogEntity;
import cn.xiaofuge.domain.trade.model.valobj.OrderStatusEnumVO;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 发货落地节点 —— 发货记录落库 + 订单流转 DELIVERED，流程终点
 */
@Slf4j
@Service("tradeRecordDeliveryNode")
public class RecordDeliveryNode extends AbstractDeliveryCaseSupport {

    @Resource
    private IOrderRepository orderRepository;

    @Override
    protected DeliveryRecordEntity doApply(DeliveryCommandEntity requestParameter,
                                           DefaultDeliveryCaseFactory.DynamicContext dynamicContext) {
        OrderAggregate order = dynamicContext.getOrder();
        DeliveryRecordEntity record = dynamicContext.getRecord();

        // 订单流转 PAID → DELIVERED（聚合根幂等断言：已发货直接放行）
        if (order.deliver()) {
            // 仅流转生效才落发货记录（防重复出码落库）
            orderRepository.saveDeliveryRecord(record);
            orderRepository.updateStatus(order.getOrderNo(), OrderStatusEnumVO.PAID,
                    OrderStatusEnumVO.DELIVERED, order.getDeliveryTime());
            orderRepository.saveOrderLog(OrderLogEntity.of(order.getId(), OrderStatusEnumVO.PAID,
                    OrderStatusEnumVO.DELIVERED, "SYSTEM", "DELIVER"));
        }
        log.info("交易发货完成. orderNo={} type={}", order.getOrderNo(), record.getDeliveryType());

        return record;
    }

    @Override
    public StrategyHandler<DeliveryCommandEntity, DefaultDeliveryCaseFactory.DynamicContext, DeliveryRecordEntity> get(
            DeliveryCommandEntity requestParameter, DefaultDeliveryCaseFactory.DynamicContext dynamicContext) {
        return defaultStrategyHandler;
    }

}
