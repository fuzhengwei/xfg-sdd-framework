package cn.xiaofuge.cases.trade.delivery.node;

import jakarta.annotation.Resource;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import cn.xiaofuge.cases.trade.delivery.AbstractDeliveryCaseSupport;
import jakarta.annotation.Resource;
import cn.xiaofuge.cases.trade.delivery.factory.DefaultDeliveryCaseFactory;
import jakarta.annotation.Resource;
import cn.xiaofuge.domain.trade.model.aggregate.OrderAggregate;
import jakarta.annotation.Resource;
import cn.xiaofuge.domain.trade.model.entity.DeliveryCommandEntity;
import jakarta.annotation.Resource;
import cn.xiaofuge.domain.trade.model.entity.DeliveryRecordEntity;
import jakarta.annotation.Resource;
import cn.xiaofuge.types.enums.ResponseCode;
import jakarta.annotation.Resource;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 装载订单节点 —— 存在性校验（状态断言在聚合根 deliver()）
 */
@Slf4j
@Service("tradeLoadOrderNode")
public class LoadOrderNode extends AbstractDeliveryCaseSupport {

    @Resource(name = "tradeExecuteDeliveryNode")
    private ExecuteDeliveryNode executeDeliveryNode;

    @Override
    protected DeliveryRecordEntity doApply(DeliveryCommandEntity requestParameter,
                                           DefaultDeliveryCaseFactory.DynamicContext dynamicContext) throws Exception {
        OrderAggregate order = orderService.queryByOrderNo(requestParameter.getOrderNo());
        if (order == null) {
            throw new AppException(ResponseCode.ORDER_NOT_EXIST.getCode(), ResponseCode.ORDER_NOT_EXIST.getInfo());
        }
        // 发货前置状态断言：仅 PAID 可发货（重复回调/手动补发已发货单在此被幂等拒绝，防止重复出码）
        order.assertStatus(cn.xiaofuge.domain.trade.model.valobj.OrderStatusEnumVO.PAID, "发货");
        dynamicContext.setOrder(order);
        log.info("交易发货-订单装载完成. orderNo={} status={} deliveryType={}",
                order.getOrderNo(), order.getStatus().getDesc(), order.getDeliveryType());

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<DeliveryCommandEntity, DefaultDeliveryCaseFactory.DynamicContext, DeliveryRecordEntity> get(
            DeliveryCommandEntity requestParameter, DefaultDeliveryCaseFactory.DynamicContext dynamicContext) {
        return executeDeliveryNode;
    }

}
