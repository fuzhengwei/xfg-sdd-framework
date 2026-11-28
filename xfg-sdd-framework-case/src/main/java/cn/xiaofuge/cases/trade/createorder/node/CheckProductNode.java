package cn.xiaofuge.cases.trade.createorder.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.xiaofuge.cases.trade.createorder.AbstractTradeOrderCaseSupport;
import cn.xiaofuge.domain.trade.model.valobj.OrderCreatedValObj;
import cn.xiaofuge.cases.trade.createorder.factory.DefaultTradeOrderCaseFactory;
import cn.xiaofuge.domain.product.model.entity.SkuEntity;
import cn.xiaofuge.domain.trade.model.entity.CreateOrderCommandEntity;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 商品校验节点（product 域）—— 装载可售 SKU 并搬运跨域快照
 */
@Slf4j
@Service("tradeCheckProductNode")
public class CheckProductNode extends AbstractTradeOrderCaseSupport {

    @Resource(name = "tradeCheckStockNode")
    private CheckStockNode checkStockNode;

    @Override
    protected OrderCreatedValObj doApply(CreateOrderCommandEntity requestParameter,
                                              DefaultTradeOrderCaseFactory.DynamicContext dynamicContext) throws Exception {
        // 上架/SKU 存在性断言收口在 product 域（2001/2002/2003）
        SkuEntity sku = productService.loadSaleableSku(requestParameter.getSkuId());
        dynamicContext.setSku(sku);
        log.info("交易下单-商品校验通过. skuId={} price={} deliveryType={}",
                sku.getId(), sku.getPrice(), sku.getDeliveryType());

        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<CreateOrderCommandEntity, DefaultTradeOrderCaseFactory.DynamicContext, OrderCreatedValObj> get(
            CreateOrderCommandEntity requestParameter, DefaultTradeOrderCaseFactory.DynamicContext dynamicContext) {
        return checkStockNode;
    }

}
