package cn.xiaofuge.cases.trade.createorder.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.xiaofuge.cases.trade.createorder.AbstractTradeOrderCaseSupport;
import cn.xiaofuge.domain.trade.model.valobj.OrderCreatedValObj;
import cn.xiaofuge.cases.trade.createorder.factory.DefaultTradeOrderCaseFactory;
import cn.xiaofuge.domain.product.adapter.port.IStockDeductPort;
import cn.xiaofuge.domain.trade.model.entity.CreateOrderCommandEntity;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 库存校验节点 —— Redis 预扣库存（两级库存第一道闸）
 * <p>
 * DB 权威扣减在落单事务内兜底（IOrderRepository.saveOrder）；
 * 预扣成功打补偿标记，后续节点失败由 CaseService 统一回补。
 */
@Slf4j
@Service("tradeCheckStockNode")
public class CheckStockNode extends AbstractTradeOrderCaseSupport {

    @Resource(name = "tradeCalculatePriceNode")
    private CalculatePriceNode calculatePriceNode;

    @Resource
    private IStockDeductPort stockDeductPort;

    @Override
    protected OrderCreatedValObj doApply(CreateOrderCommandEntity requestParameter,
                                              DefaultTradeOrderCaseFactory.DynamicContext dynamicContext) throws Exception {
        boolean deducted = stockDeductPort.preDeduct(requestParameter.getSkuId(), requestParameter.getCount());
        if (!deducted) {
            throw new AppException(ResponseCode.STOCK_NOT_ENOUGH.getCode(), ResponseCode.STOCK_NOT_ENOUGH.getInfo());
        }
        dynamicContext.setStockPreDeducted(true);
        log.info("交易下单-Redis 预扣成功. skuId={} count={}",
                requestParameter.getSkuId(), requestParameter.getCount());

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<CreateOrderCommandEntity, DefaultTradeOrderCaseFactory.DynamicContext, OrderCreatedValObj> get(
            CreateOrderCommandEntity requestParameter, DefaultTradeOrderCaseFactory.DynamicContext dynamicContext) {
        return calculatePriceNode;
    }

}
