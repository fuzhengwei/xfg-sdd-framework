package cn.xiaofuge.domain.payment.service.pay.channel;

import cn.xiaofuge.domain.payment.model.aggregate.PaymentOrderAggregate;
import cn.xiaofuge.domain.payment.model.entity.NotifyResultEntity;
import cn.xiaofuge.domain.payment.model.valobj.PaymentChannelEnumVO;

import java.util.Map;

/**
 * 支付渠道策略接口（领域策略，参考 group-buy-market IRefundOrderStrategy 模式）
 * <p>
 * 一个渠道一个策略实现（mock/wechat/alipay），实现内聚在领域层（本包）；
 * 渠道 SDK 等外部能力经 domain port（adapter/port 定义，infrastructure 委托 gateway 实现）触达；
 * 领域服务 PaymentService 按 channel() 组装路由表并回落 Mock，不感知具体渠道 SDK。
 */
public interface IPayChannelStrategy {

    /**
     * 策略所属渠道（路由键，PaymentChannelEnumVO.code）
     */
    PaymentChannelEnumVO channel();

    /**
     * 渠道预支付：返回预支付参数（prepay_id / code_url / mockPayNo）
     */
    String prepay(PaymentOrderAggregate paymentOrder);

    /**
     * 验签并解析渠道回调报文；验签失败抛 AppException（2202）
     *
     * @param payload 回调原始报文（支付宝为表单串，微信为 JSON body）
     * @param headers 回调 HTTP 头（微信 V3 验签材料；Mock/支付宝可为 null）
     */
    NotifyResultEntity parseNotify(String payload, Map<String, String> headers);

}
