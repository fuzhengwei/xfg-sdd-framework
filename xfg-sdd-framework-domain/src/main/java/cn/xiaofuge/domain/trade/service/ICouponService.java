package cn.xiaofuge.domain.trade.service;

import cn.xiaofuge.domain.trade.model.entity.CouponEntity;
import cn.xiaofuge.domain.trade.model.entity.UserCouponEntity;
import cn.xiaofuge.domain.trade.model.valobj.UserCouponStatusEnumVO;

import java.util.List;

/**
 * 优惠券领域服务接口
 * <p>
 * 职责：领券（防超发）、可领列表、我的券；用券抵扣在价格责任链（CouponPriceCalculator），
 * 核销收口在下单领域服务（OrderService.createOrder），本服务不参与下单链路。
 */
public interface ICouponService {

    /**
     * 领券（防超发：发完/停发/不在有效期抛 2111）
     */
    CouponEntity receive(String userId, Long couponId);

    /**
     * 可领取券列表（发放中 + 有效期 + 未发完）
     */
    List<CouponEntity> queryAvailable(int limit);

    /**
     * 我的券列表（可按状态过滤）
     */
    List<UserCouponEntity> queryMine(String userId, UserCouponStatusEnumVO status, int limit);

}
