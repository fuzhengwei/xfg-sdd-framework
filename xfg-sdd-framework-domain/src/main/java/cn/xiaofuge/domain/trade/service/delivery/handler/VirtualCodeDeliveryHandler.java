package cn.xiaofuge.domain.trade.service.delivery.handler;

import cn.xiaofuge.domain.product.model.valobj.DeliveryTypeEnumVO;
import cn.xiaofuge.domain.trade.adapter.port.ICodePoolPort;
import cn.xiaofuge.domain.trade.model.aggregate.OrderAggregate;
import cn.xiaofuge.domain.trade.service.delivery.DeliveryHandler;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 虚拟兑换码发货策略
 * <p>
 * 从码池原子取码（ICodePoolPort），码池耗尽抛 2107 由编排层感知告警。
 */
@Slf4j
@Component
public class VirtualCodeDeliveryHandler implements DeliveryHandler {

    @Resource
    private ICodePoolPort codePoolPort;

    @Override
    public boolean match(DeliveryTypeEnumVO deliveryType) {
        return deliveryType == DeliveryTypeEnumVO.VIRTUAL_CODE;
    }

    @Override
    public String deliver(OrderAggregate order) {
        String code = codePoolPort.takeCode(order.getId());
        if (code == null) {
            log.error("兑换码码池耗尽. orderId={}", order.getId());
            throw new AppException(ResponseCode.CODE_POOL_EMPTY.getCode(), ResponseCode.CODE_POOL_EMPTY.getInfo());
        }
        log.info("虚拟兑换码出码成功. orderId={}", order.getId());
        return code;
    }

}
