package cn.xiaofuge.cases.trade.createorder;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.xiaofuge.cases.ITradeOrderCaseService;
import cn.xiaofuge.domain.trade.model.valobj.OrderCreatedValObj;
import cn.xiaofuge.cases.trade.createorder.factory.DefaultTradeOrderCaseFactory;
import cn.xiaofuge.domain.product.adapter.port.IStockDeductPort;
import cn.xiaofuge.domain.trade.model.aggregate.OrderAggregate;
import cn.xiaofuge.domain.trade.model.entity.CreateOrderCommandEntity;
import cn.xiaofuge.domain.trade.service.IOrderService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 交易下单用例服务实现（wrench 策略树驱动 + 统一异常/补偿收口）
 */
@Slf4j
@Service
public class TradeOrderCaseService implements ITradeOrderCaseService {

    @Resource
    private DefaultTradeOrderCaseFactory tradeOrderCaseFactory;

    @Resource
    private IOrderService orderService;

    @Resource
    private IStockDeductPort stockDeductPort;

    @Override
    public OrderCreatedValObj createOrder(CreateOrderCommandEntity command) {
        DefaultTradeOrderCaseFactory.DynamicContext context = DefaultTradeOrderCaseFactory.DynamicContext.builder().build();
        try {
            StrategyHandler<CreateOrderCommandEntity, DefaultTradeOrderCaseFactory.DynamicContext, OrderCreatedValObj> handler =
                    tradeOrderCaseFactory.strategyHandler();
            return handler.apply(command, context);
        } catch (Exception e) {
            compensate(command, context, e);
            // AppException 原样抛出由 Trigger 统一收口；未知异常转 2105
            if (e instanceof cn.xiaofuge.types.exception.AppException appException) {
                throw appException;
            }
            log.error("交易下单未知异常. userId={} skuId={}", command.getUserId(), command.getSkuId(), e);
            throw new cn.xiaofuge.types.exception.AppException(
                    cn.xiaofuge.types.enums.ResponseCode.ORDER_CREATE_ERROR.getCode(),
                    cn.xiaofuge.types.enums.ResponseCode.ORDER_CREATE_ERROR.getInfo());
        }
    }

    @Override
    public void cancelOrder(String orderNo, String userId) {
        // 状态断言收口在聚合根（仅 CREATED 可取消）
        OrderAggregate order = orderService.cancelOrder(orderNo, userId);
        // 库存回补（Redis + DB 同步回补，补偿动作无需强一致）
        for (var item : order.getItems()) {
            stockDeductPort.restore(item.getSkuId(), item.getCount());
        }
        log.info("订单取消补偿完成. orderNo={} userId={}", orderNo, userId);
    }

    /**
     * 失败补偿：订单已落库 → 自动取消（含库存回补）；仅预扣未落单 → 回补 Redis 预扣额
     * <p>
     * 回补 Redis 预扣额与 IStockDeductPort.restore 不同：落单失败时 DB 库存未扣，
     * 只回补 Redis（restorePreDeducted），避免重复回补。
     */
    private void compensate(CreateOrderCommandEntity command, DefaultTradeOrderCaseFactory.DynamicContext context, Exception cause) {
        try {
            if (context.isOrderCreated() && context.getOrder() != null) {
                orderService.cancelOrder(context.getOrder().getOrderNo(), command.getUserId());
                for (var item : context.getOrder().getItems()) {
                    stockDeductPort.restore(item.getSkuId(), item.getCount());
                }
                log.info("下单失败补偿完成（订单已取消+库存回补）. orderNo={}", context.getOrder().getOrderNo());
            } else if (context.isStockPreDeducted() && command.getSkuId() != null) {
                // 仅回补 Redis 预扣额（DB 未扣）
                stockDeductPort.restoreRedisOnly(command.getSkuId(), command.getCount());
                log.info("下单失败补偿完成（Redis 预扣回补）. skuId={} count={}", command.getSkuId(), command.getCount());
            }
        } catch (Exception e) {
            log.error("下单失败补偿异常（需人工核对库存）. skuId={} count={}", command.getSkuId(), command.getCount(), e);
        }
    }

}
