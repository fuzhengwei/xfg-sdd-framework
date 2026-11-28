package cn.xiaofuge.domain.trade.service.delivery.handler;

import cn.xiaofuge.domain.product.model.valobj.DeliveryTypeEnumVO;
import cn.xiaofuge.domain.trade.model.aggregate.OrderAggregate;
import cn.xiaofuge.domain.trade.service.delivery.DeliveryHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 实物物流发货策略（预留空实现）
 * <p>
 * 物流域沉淀后接入快递模板与运单创建，本期仅保证策略位稳定。
 */
@Slf4j
@Component
public class ExpressDeliveryHandler implements DeliveryHandler {

    @Override
    public boolean match(DeliveryTypeEnumVO deliveryType) {
        return deliveryType == DeliveryTypeEnumVO.EXPRESS;
    }

    @Override
    public String deliver(OrderAggregate order) {
        // 预留：物流域沉淀后创建运单
        throw new UnsupportedOperationException("物流发货暂未开放");
    }

}
