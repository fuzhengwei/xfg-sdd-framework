package cn.xiaofuge.domain.payment.adapter.repository;

import cn.xiaofuge.domain.payment.model.aggregate.PaymentOrderAggregate;

/**
 * 支付单仓储接口（domain 定义，infrastructure 实现）
 */
public interface IPaymentOrderRepository {

    /**
     * 保存支付单；merchantOrderId 唯一约束冲突视为重复创建，返回已有单
     */
    PaymentOrderAggregate saveOrder(PaymentOrderAggregate order);

    /**
     * 按商户单号查支付单；不存在返回 null
     */
    PaymentOrderAggregate queryByMerchantOrderId(String merchantOrderId);

    /**
     * 回写渠道预支付参数
     */
    void updatePrepayInfo(Long id, String channelCode, String prepayInfo);

    /**
     * 状态流转更新（乐观幂等）：仅当当前状态为 WAITING 时生效
     *
     * @return true 更新生效；false 幂等跳过
     */
    boolean updateStatusToSuccess(Long id, String channelTradeNo, java.util.Date payTime);

}
