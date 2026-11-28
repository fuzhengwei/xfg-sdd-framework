package cn.xiaofuge.cases.trade.delivery.node;

import jakarta.annotation.Resource;
import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import jakarta.annotation.Resource;
import cn.xiaofuge.cases.trade.delivery.AbstractDeliveryCaseSupport;
import jakarta.annotation.Resource;
import cn.xiaofuge.cases.trade.delivery.factory.DefaultDeliveryCaseFactory;
import jakarta.annotation.Resource;
import cn.xiaofuge.domain.trade.model.entity.DeliveryCommandEntity;
import jakarta.annotation.Resource;
import cn.xiaofuge.domain.trade.model.entity.DeliveryRecordEntity;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 发货树根节点
 */
@Slf4j
@Service("tradeDeliveryRootNode")
public class DeliveryRootNode extends AbstractDeliveryCaseSupport {

    @Resource(name = "tradeLoadOrderNode")
    private LoadOrderNode loadOrderNode;

    @Override
    protected DeliveryRecordEntity doApply(DeliveryCommandEntity requestParameter,
                                           DefaultDeliveryCaseFactory.DynamicContext dynamicContext) throws Exception {
        log.info("交易发货-RootNode. orderNo={}", requestParameter.getOrderNo());
        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<DeliveryCommandEntity, DefaultDeliveryCaseFactory.DynamicContext, DeliveryRecordEntity> get(
            DeliveryCommandEntity requestParameter, DefaultDeliveryCaseFactory.DynamicContext dynamicContext) {
        return loadOrderNode;
    }

}
