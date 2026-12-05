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
import cn.xiaofuge.domain.trade.model.entity.CreateOrderCommandEntity;
import jakarta.annotation.Resource;
import cn.xiaofuge.domain.trade.model.aggregate.OrderAggregate;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 落单节点（trade 域）—— 创建订单（仓储事务内含 DB 权威扣库存），打补偿标记
 */
@Slf4j
@Service("tradeCreateOrderNode")
public class CreateOrderNode extends AbstractTradeOrderCaseSupport {

    @Resource(name = "tradeCreatePayOrderNode")
    private CreatePayOrderNode createPayOrderNode;

    @Override
    protected OrderCreatedValObj doApply(CreateOrderCommandEntity requestParameter,
                                              DefaultTradeOrderCaseFactory.DynamicContext dynamicContext) throws Exception {
        // 组装含 SKU 快照的落单命令（跨域快照由编排层搬运，trade 域不感知 product 域）
        CreateOrderCommandEntity command = CreateOrderCommandEntity.builder()
                .userId(requestParameter.getUserId())
                .skuId(requestParameter.getSkuId())
                .skuName(dynamicContext.getSku().getSkuName())
                .count(requestParameter.getCount())
                .unitPrice(dynamicContext.getSku().getPrice())
                .skuExtJson(dynamicContext.getSku().getExtJson())
                .deliveryType(dynamicContext.getSku().getDeliveryType())
                .amount(dynamicContext.getAmount())
                .userCouponId(requestParameter.getUserCouponId())
                .addressNo(requestParameter.getAddressNo())
                .email(requestParameter.getEmail())
                .remark(requestParameter.getRemark())
                .build();

        OrderAggregate order = orderService.createOrder(command);
        dynamicContext.setOrder(order);
        dynamicContext.setOrderCreated(true);
        log.info("交易下单-订单落库成功. orderNo={} payPrice={}",
                order.getOrderNo(), order.getAmount().getPayPrice());

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<CreateOrderCommandEntity, DefaultTradeOrderCaseFactory.DynamicContext, OrderCreatedValObj> get(
            CreateOrderCommandEntity requestParameter, DefaultTradeOrderCaseFactory.DynamicContext dynamicContext) {
        return createPayOrderNode;
    }

}
