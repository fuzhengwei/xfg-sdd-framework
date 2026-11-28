package cn.xiaofuge.cases;

import cn.xiaofuge.domain.trade.model.entity.AftersaleEntity;

/**
 * 售后用例服务接口（跨域编排：trade 售后单 + payment 渠道退款）
 */
public interface IAftersaleCaseService {

    /**
     * 申请售后并执行退款（自动同意直达退款；渠道拒绝/异常售后单落 FAILED 可重新申请）
     */
    AftersaleEntity applyAndRefund(String userId, String orderNo, String reason);

}
