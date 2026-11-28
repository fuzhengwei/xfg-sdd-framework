package cn.xiaofuge.domain.trade.service;

import cn.xiaofuge.domain.product.model.valobj.DeliveryTypeEnumVO;
import cn.xiaofuge.domain.trade.model.aggregate.OrderAggregate;
import cn.xiaofuge.domain.trade.model.entity.DeliveryRecordEntity;
import cn.xiaofuge.domain.trade.service.delivery.DeliveryHandler;

import java.util.Date;
import java.util.List;

/**
 * 发货领域服务接口
 */
public interface IDeliveryService {

    /**
     * 按 deliveryType 路由发货策略并执行，产出发货记录（含产物内容）
     */
    DeliveryRecordEntity deliver(OrderAggregate order);

    /**
     * 按订单 ID 查发货记录
     */
    java.util.List<DeliveryRecordEntity> queryByOrderId(Long orderId);

}
