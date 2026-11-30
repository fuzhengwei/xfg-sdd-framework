package cn.xiaofuge.domain.payment.adapter.port;

import cn.xiaofuge.domain.payment.model.aggregate.PaymentOrderAggregate;
import cn.xiaofuge.domain.payment.model.entity.NotifyResultEntity;
import cn.xiaofuge.domain.payment.model.entity.RefundCommandEntity;
import cn.xiaofuge.domain.payment.model.entity.RefundNotifyEntity;
import cn.xiaofuge.domain.payment.model.entity.RefundResultEntity;

import java.util.Map;

/**
 * 微信渠道网关端口（domain 定义，infrastructure 实现——同 repository 适配 dao）
 * <p>
 * 微信支付 V3 能力出口（JSAPI 下单预支付 / 回调验签解密），
 * 由 infrastructure/adapter/port 委托 WechatPayChannelGateway 封装实现。
 */
public interface IWechatPayGatewayPort {

    /**
     * 渠道预支付：返回预支付参数（prepay_id / 支付签名串）
     */
    String prepay(PaymentOrderAggregate paymentOrder);

    /**
     * 验签并解密微信支付异步回调报文；验签失败抛 AppException（2202）
     *
     * @param payload 回调 JSON body
     * @param headers 回调 HTTP 头（Wechatpay-Timestamp/Nonce/Signature/Serial，验签必需）
     */
    NotifyResultEntity parseNotify(String payload, Map<String, String> headers);


    /**
     * 渠道退款（outRefundNo 幂等）；渠道拒绝/异常抛出由调用方留痕
     */
    RefundResultEntity refund(RefundCommandEntity refundCommand);

    /**
     * 验签并解密微信退款异步通知（REFUND.SUCCESS/ABNORMAL/CLOSED 事件）；
     * 验签失败抛 AppException（2202）
     */
    RefundNotifyEntity parseRefundNotify(String payload, Map<String, String> headers);

    /**
     * 主动查询交易状态（微信查单 API）：SUCCESS 返回 success=true；
     * 订单不存在等异常返回 success=false（不抛出，由调用方决定补偿动作）
     */
    NotifyResultEntity queryTradeStatus(String outTradeNo);
}
