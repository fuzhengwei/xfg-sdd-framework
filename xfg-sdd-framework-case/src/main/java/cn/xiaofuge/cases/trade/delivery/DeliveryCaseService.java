package cn.xiaofuge.cases.trade.delivery;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.xiaofuge.cases.IDeliveryCaseService;
import cn.xiaofuge.cases.trade.delivery.factory.DefaultDeliveryCaseFactory;
import cn.xiaofuge.domain.trade.model.entity.DeliveryCommandEntity;
import cn.xiaofuge.domain.trade.model.entity.DeliveryRecordEntity;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 发货用例服务实现（wrench 策略树驱动）
 */
@Slf4j
@Service
public class DeliveryCaseService implements IDeliveryCaseService {

    @Resource
    private DefaultDeliveryCaseFactory deliveryCaseFactory;

    @Override
    public DeliveryRecordEntity deliver(DeliveryCommandEntity command) {
        try {
            StrategyHandler<DeliveryCommandEntity, DefaultDeliveryCaseFactory.DynamicContext, DeliveryRecordEntity> handler =
                    deliveryCaseFactory.strategyHandler();
            return handler.apply(command, DefaultDeliveryCaseFactory.DynamicContext.builder().build());
        } catch (cn.xiaofuge.types.exception.AppException e) {
            log.error("发货业务异常. orderNo={} code={}", command.getOrderNo(), e.getCode());
            throw e;
        } catch (Exception e) {
            log.error("发货未知异常. orderNo={}", command.getOrderNo(), e);
            throw new cn.xiaofuge.types.exception.AppException(
                    cn.xiaofuge.types.enums.ResponseCode.DELIVERY_FAIL.getCode(),
                    cn.xiaofuge.types.enums.ResponseCode.DELIVERY_FAIL.getInfo());
        }
    }

}
