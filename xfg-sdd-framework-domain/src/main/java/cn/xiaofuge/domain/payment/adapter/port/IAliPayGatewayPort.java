package cn.xiaofuge.domain.payment.adapter.port;

import cn.xiaofuge.domain.payment.model.aggregate.PaymentOrderAggregate;
import cn.xiaofuge.domain.payment.model.entity.NotifyResultEntity;

/**
 * 支付宝渠道网关端口（domain 定义，infrastructure 实现——同 repository 适配 dao）
 * <p>
 * 支付宝开放平台能力出口（下单预支付 / 回调验签解析），
 * 由 infrastructure/adapter/port 委托 AliPayChannelGateway 封装实现。
 */
public interface IAliPayGatewayPort {

    /**
     * 渠道预支付：返回预支付参数（prepay_id / 支付表单）
     */
    String prepay(PaymentOrderAggregate paymentOrder);

    /**
     * 验签并解析支付宝异步回调报文；验签失败抛 AppException（2202）
     */
    NotifyResultEntity parseNotify(String payload);

}
