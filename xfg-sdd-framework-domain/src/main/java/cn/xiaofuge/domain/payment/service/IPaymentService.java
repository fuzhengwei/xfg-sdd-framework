package cn.xiaofuge.domain.payment.service;

import cn.xiaofuge.domain.payment.model.aggregate.PaymentOrderAggregate;
import cn.xiaofuge.domain.payment.model.entity.NotifyResultEntity;

import java.util.Map;

/**
 * 支付领域服务接口（独立支付域，对齐 ruoyi pay）
 */
public interface IPaymentService {

    /**
     * 创建支付单并发起渠道预支付（merchantOrderId 幂等：重复创建返回已有单）
     *
     * @param merchantOrderId 商户单号（= 订单号）
     * @param userId          用户
     * @param amount          金额（分）
     * @param channelCode     渠道编码
     * @return 支付单聚合（含 prepayInfo）
     */
    PaymentOrderAggregate createPaymentOrder(String merchantOrderId, String userId, int amount, String channelCode);

    /**
     * 验签并解析渠道回调报文；验签失败抛 2202
     *
     * @param channelCode 渠道编码
     * @param payload     回调原始报文
     * @param headers     回调 HTTP 头（微信 V3 验签材料；可为 null）
     */
    NotifyResultEntity parseNotify(String channelCode, String payload, Map<String, String> headers);

    /**
     * 支付成功流转：WAITING → SUCCESS（幂等，重复回调返回 changed=false）
     */
    PaymentOrderAggregate markPaymentSuccess(String merchantOrderId, String channelTradeNo);

    /**
     * 按商户单号查支付单；不存在返回 null
     */
    PaymentOrderAggregate queryByMerchantOrderId(String merchantOrderId);

}
