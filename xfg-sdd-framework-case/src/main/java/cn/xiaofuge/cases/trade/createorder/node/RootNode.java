package cn.xiaofuge.cases.trade.createorder.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.xiaofuge.cases.trade.createorder.AbstractTradeOrderCaseSupport;
import cn.xiaofuge.domain.trade.model.valobj.OrderCreatedValObj;
import cn.xiaofuge.cases.trade.createorder.factory.DefaultTradeOrderCaseFactory;
import cn.xiaofuge.domain.trade.model.entity.CreateOrderCommandEntity;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 下单树根节点 —— 初始化上下文，路由到商品校验
 */
@Slf4j
@Service("tradeCreateRootNode")
public class RootNode extends AbstractTradeOrderCaseSupport {

    @Resource(name = "tradeCheckProductNode")
    private CheckProductNode checkProductNode;

    @Override
    protected OrderCreatedValObj doApply(CreateOrderCommandEntity requestParameter,
                                              DefaultTradeOrderCaseFactory.DynamicContext dynamicContext) throws Exception {
        log.info("交易下单-RootNode. userId={} skuId={} count={}",
                requestParameter.getUserId(), requestParameter.getSkuId(), requestParameter.getCount());
        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<CreateOrderCommandEntity, DefaultTradeOrderCaseFactory.DynamicContext, OrderCreatedValObj> get(
            CreateOrderCommandEntity requestParameter, DefaultTradeOrderCaseFactory.DynamicContext dynamicContext) {
        return checkProductNode;
    }

}
