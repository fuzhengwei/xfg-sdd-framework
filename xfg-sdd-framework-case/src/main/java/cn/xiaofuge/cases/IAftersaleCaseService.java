package cn.xiaofuge.cases;

import cn.xiaofuge.domain.trade.model.entity.AftersaleEntity;

import java.util.Map;

/**
 * 售后用例服务接口（跨域编排：trade 售后单 + payment 渠道退款）
 */
public interface IAftersaleCaseService {

    /**
     * 申请售后并执行退款（自动同意直达退款；渠道拒绝/异常售后单落 FAILED 可重新申请）；
     * 渠道异步终态（微信 PROCESSING）时售后单落「退款中」，终态由退款回调推进
     */
    AftersaleEntity applyAndRefund(String userId, String orderNo, String reason);

    /**
     * 渠道退款异步通知编排（微信退款终态回推）：验签解析 → 按商户退款单号定位售后单
     * → SUCCESS 闭环（订单 REFUNDED）/ ABNORMAL/CLOSED 失败留痕（可重新申请）；
     * 幂等可重入（终态单跳过，重复回调安全）
     */
    void refundNotify(String channelCode, String payload, Map<String, String> headers);

}
