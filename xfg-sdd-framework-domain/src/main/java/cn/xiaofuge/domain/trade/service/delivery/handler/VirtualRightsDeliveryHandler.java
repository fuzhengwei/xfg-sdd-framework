package cn.xiaofuge.domain.trade.service.delivery.handler;

import cn.xiaofuge.domain.product.model.valobj.DeliveryTypeEnumVO;
import cn.xiaofuge.domain.trade.adapter.port.IMemberRightsPort;
import cn.xiaofuge.domain.trade.model.aggregate.OrderAggregate;
import cn.xiaofuge.domain.trade.service.delivery.DeliveryHandler;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 虚拟权益开通发货策略
 * <p>
 * 经 IMemberRightsPort 防腐层开通权益（当前基础设施为模拟实现），
 * 未来对接 member 域时仅替换 Port 实现。
 */
@Slf4j
@Component
public class VirtualRightsDeliveryHandler implements DeliveryHandler {

    /** 默认权益时长（天） */
    private static final int DEFAULT_RIGHTS_DAYS = 365;

    @Resource
    private IMemberRightsPort memberRightsPort;

    @Override
    public boolean match(DeliveryTypeEnumVO deliveryType) {
        return deliveryType == DeliveryTypeEnumVO.VIRTUAL_RIGHTS;
    }

    @Override
    public String deliver(OrderAggregate order) {
        String credential = memberRightsPort.grantRights(order.getUserId(), order.getId(), DEFAULT_RIGHTS_DAYS);
        log.info("虚拟权益开通成功. orderId={}", order.getId());
        return credential;
    }

}
