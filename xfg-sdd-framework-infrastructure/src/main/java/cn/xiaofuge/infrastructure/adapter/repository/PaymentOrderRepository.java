package cn.xiaofuge.infrastructure.adapter.repository;

import cn.xiaofuge.domain.payment.adapter.repository.IPaymentOrderRepository;
import cn.xiaofuge.domain.payment.model.aggregate.PaymentOrderAggregate;
import cn.xiaofuge.domain.payment.model.valobj.PaymentStatusEnumVO;
import cn.xiaofuge.infrastructure.dao.IPaymentOrderDao;
import cn.xiaofuge.infrastructure.dao.po.PaymentOrderPO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

/**
 * 统一支付单仓储实现（PO ↔ Entity 手写 builder 转换）
 */
@Slf4j
@Repository
public class PaymentOrderRepository implements IPaymentOrderRepository {

    @Resource
    private IPaymentOrderDao paymentOrderDao;

    @Override
    public PaymentOrderAggregate saveOrder(PaymentOrderAggregate order) {
        try {
            paymentOrderDao.insert(PaymentOrderPO.builder()
                    .merchantOrderId(order.getMerchantOrderId())
                    .userId(order.getUserId())
                    .amount(order.getAmount())
                    .channelCode(order.getChannelCode())
                    .status(order.getStatus().getCode())
                    .build());
        } catch (DuplicateKeyException e) {
            // merchantOrderId 唯一约束冲突：并发重复创建，幂等返回已有单
            log.info("支付单并发重复创建，幂等返回. merchantOrderId={}", order.getMerchantOrderId());
        }
        return queryByMerchantOrderId(order.getMerchantOrderId());
    }

    @Override
    public PaymentOrderAggregate queryByMerchantOrderId(String merchantOrderId) {
        return toAggregate(paymentOrderDao.queryByMerchantOrderId(merchantOrderId));
    }

    @Override
    public void updatePrepayInfo(Long id, String channelCode, String prepayInfo) {
        paymentOrderDao.updatePrepayInfo(id, channelCode, prepayInfo);
    }

    @Override
    public boolean updateStatusToSuccess(Long id, String channelTradeNo, java.util.Date payTime) {
        return paymentOrderDao.updateStatusToSuccess(id, channelTradeNo, payTime) == 1;
    }

    // ---------------- 内部转换 ----------------

    private PaymentOrderAggregate toAggregate(PaymentOrderPO orderPO) {
        if (orderPO == null) {
            return null;
        }
        return PaymentOrderAggregate.builder()
                .id(orderPO.getId())
                .merchantOrderId(orderPO.getMerchantOrderId())
                .userId(orderPO.getUserId())
                .amount(orderPO.getAmount())
                .channelCode(orderPO.getChannelCode())
                .status(PaymentStatusEnumVO.valueOfCode(orderPO.getStatus()))
                .channelTradeNo(orderPO.getChannelTradeNo())
                .prepayInfo(orderPO.getPrepayInfo())
                .expireTime(orderPO.getExpireTime())
                .payTime(orderPO.getPayTime())
                .build();
    }

}
