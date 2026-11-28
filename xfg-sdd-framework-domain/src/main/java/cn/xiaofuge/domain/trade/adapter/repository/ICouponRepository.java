package cn.xiaofuge.domain.trade.adapter.repository;

import cn.xiaofuge.domain.trade.model.entity.CouponEntity;
import cn.xiaofuge.domain.trade.model.entity.UserCouponEntity;
import cn.xiaofuge.domain.trade.model.valobj.UserCouponStatusEnumVO;

import java.util.List;

/**
 * 优惠券仓储接口（domain 定义，infrastructure 适配 coupon/user_coupon 表）
 */
public interface ICouponRepository {

    /**
     * 按券 ID 查询券面信息
     */
    CouponEntity queryCouponById(Long couponId);

    /**
     * 查询可领取券列表（发放中 + 有效期窗口内 + 未发完）
     */
    List<CouponEntity> queryAvailableCoupons(int limit);

    /**
     * 领券（防超发：条件更新 issued_count，发完/停发返回 false）
     */
    boolean receiveCoupon(String userId, Long couponId);

    /**
     * 查询用户券列表（可按状态过滤，statusCode 为 null 查全部）
     */
    List<UserCouponEntity> queryByUser(String userId, UserCouponStatusEnumVO statusCode, int limit);

    /**
     * 按用户券 ID 查询（归属校验：仅返回持有人本人的券）
     */
    UserCouponEntity queryUserCoupon(Long userCouponId, String userId);

    /**
     * 核销（下单成功闭环调用）：UNUSED → USED 并回写核销订单号；非 UNUSED 返回 false
     */
    boolean markUsed(Long userCouponId, String orderNo);

}
