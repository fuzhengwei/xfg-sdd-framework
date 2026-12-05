package cn.xiaofuge.domain.payment.adapter.port;

import cn.xiaofuge.domain.payment.model.aggregate.PaymentOrderAggregate;
import cn.xiaofuge.domain.payment.model.entity.NotifyResultEntity;
import cn.xiaofuge.domain.payment.model.entity.RefundCommandEntity;
import cn.xiaofuge.domain.payment.model.entity.RefundNotifyEntity;
import cn.xiaofuge.domain.payment.model.entity.RefundResultEntity;

/**
 * 蓝兔渠道网关端口（domain 定义，infrastructure 实现——同 repository 适配 dao）
 * <p>
 * 蓝兔支付（ltzf，聚合微信/支付宝收银）能力出口（扫码预支付 / MD5 签名回调验签 /
 * 退款 / 交易查询），由 infrastructure/adapter/port 委托 LtzfPayChannelGateway
 * 封装 ltzf-sdk-java 实现。
 */
public interface ILtzfPayGatewayPort {

    /**
     * 渠道预支付：返回预支付参数（微信原生 code_url 收款码内容）
     */
    String prepay(PaymentOrderAggregate paymentOrder);

    /**
     * 验签并解析蓝兔支付异步回调报文（form-urlencoded）；验签失败抛 AppException（2202）
     */
    NotifyResultEntity parseNotify(String payload);

    /**
     * 渠道退款（outRefundNo 幂等）；受理成功后终态由蓝兔退款异步通知确认
     */
    RefundResultEntity refund(RefundCommandEntity refundCommand);

    /**
     * 验签并解析蓝兔退款异步通知（code=0 退款成功终态）；验签失败抛 AppException（2202）
     */
    RefundNotifyEntity parseRefundNotify(String payload);

    /**
     * 主动查询交易状态（蓝兔查单 API）：pay_status=1（已支付）返回 success=true；
     * 未支付/查询异常返回 success=false（不抛出，由调用方决定补偿动作）
     */
    NotifyResultEntity queryTradeStatus(String outTradeNo);
}
