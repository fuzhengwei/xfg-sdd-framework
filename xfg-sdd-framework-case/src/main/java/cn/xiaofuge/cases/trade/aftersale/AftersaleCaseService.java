package cn.xiaofuge.cases.trade.aftersale;

import cn.xiaofuge.cases.IAftersaleCaseService;
import cn.xiaofuge.domain.payment.model.aggregate.PaymentOrderAggregate;
import cn.xiaofuge.domain.payment.model.entity.RefundCommandEntity;
import cn.xiaofuge.domain.payment.model.entity.RefundResultEntity;
import cn.xiaofuge.domain.payment.service.IPaymentService;
import cn.xiaofuge.domain.trade.model.entity.AftersaleEntity;
import cn.xiaofuge.domain.trade.model.valobj.AftersaleStatusEnumVO;
import cn.xiaofuge.domain.trade.service.IAftersaleService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 售后用例编排（cases/trade/aftersale，按用例分包）
 * <p>
 * 编排链：apply（trade 域校验落单）→ refund（payment 域渠道退款，按原支付渠道路由）
 * → markSuccess/markFailed（trade 域闭环 + 订单 REFUNDED 流转）。
 * 退款异常收口：失败原因落售后单 failReason，不抛出中断（用户可重新申请）。
 */
@Slf4j
@Service
public class AftersaleCaseService implements IAftersaleCaseService {

    @Resource
    private IAftersaleService aftersaleService;

    @Resource
    private IPaymentService paymentService;

    @Override
    public AftersaleEntity applyAndRefund(String userId, String orderNo, String reason) {
        // 1. trade 域：校验 + 售后单落单（APPLY）
        AftersaleEntity aftersale = aftersaleService.apply(userId, orderNo, reason);

        // 2. payment 域：按原支付渠道发起退款（payment 单渠道优先，回落订单留痕渠道）
        String channelCode = resolveChannelCode(orderNo, aftersale.getUserId());
        RefundResultEntity result;
        try {
            result = paymentService.refund(RefundCommandEntity.builder()
                    .channelCode(channelCode)
                    .outRefundNo(aftersale.getAfterSaleNo())
                    .outTradeNo(orderNo)
                    .refundAmount(aftersale.getRefundAmount())
                    .reason(reason)
                    .build());
        } catch (Exception e) {
            // 渠道异常（网络/SDK/状态拒绝）→ 售后单 FAILED 留痕，不向用户抛内部细节
            String failReason = e.getClass().getSimpleName() + ": " + e.getMessage();
            aftersaleService.markFailed(aftersale.getAfterSaleNo(), truncate(failReason));
            log.error("售后退款渠道异常. afterSaleNo={} orderNo={} channel={}",
                    aftersale.getAfterSaleNo(), orderNo, channelCode, e);
            aftersale.setStatus(AftersaleStatusEnumVO.FAILED);
            aftersale.setFailReason(truncate(failReason));
            return aftersale;
        }

        // 3. 闭环：成功 → SUCCESS + 订单 REFUNDED；渠道明确拒绝 → FAILED
        if (result.isSuccess()) {
            aftersaleService.markSuccess(aftersale.getAfterSaleNo(), result.getChannelRefundNo());
        } else {
            aftersaleService.markFailed(aftersale.getAfterSaleNo(),
                    truncate(result.getErrorMessage() == null ? "渠道退款失败" : result.getErrorMessage()));
        }
        return aftersaleService.queryByAfterSaleNo(aftersale.getAfterSaleNo());
    }

    /**
     * 解析退款渠道：优先原支付单渠道（回调成功时已回写），无支付单信息回落 Mock 兜底
     */
    private String resolveChannelCode(String orderNo, String userId) {
        PaymentOrderAggregate paymentOrder = paymentService.queryByMerchantOrderId(orderNo);
        if (paymentOrder != null && paymentOrder.getChannelCode() != null) {
            return paymentOrder.getChannelCode();
        }
        log.info("售后退款未查到原支付渠道，回落 Mock. orderNo={}", orderNo);
        return "mock";
    }

    private String truncate(String msg) {
        return msg == null ? null : msg.substring(0, Math.min(msg.length(), 500));
    }

}
