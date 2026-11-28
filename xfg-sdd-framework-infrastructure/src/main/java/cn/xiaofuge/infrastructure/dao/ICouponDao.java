package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.CouponPO;
import cn.xiaofuge.infrastructure.dao.po.UserCouponPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 优惠券 DAO（coupon + user_coupon）
 */
@Mapper
public interface ICouponDao {

    /** 按券 ID 查询券面信息 */
    CouponPO queryCouponById(@Param("couponId") Long couponId);

    /** 可领取券：ENABLE + 有效期窗口 + 未发完 */
    List<CouponPO> queryAvailableCoupons(@Param("limit") int limit);

    /** 领券防超发：条件更新已发放数量，命中返回 1 */
    int increaseIssuedCount(@Param("couponId") Long couponId);

    /** 写入用户持券记录 */
    void insertUserCoupon(@Param("userId") String userId, @Param("couponId") Long couponId);

    /** 按用户查询持券列表（可按状态过滤，联表装配券面信息） */
    List<UserCouponPO> queryByUser(@Param("userId") String userId,
                                   @Param("statusCode") Integer statusCode,
                                   @Param("limit") int limit);

    /** 归属过滤查询（仅持有人本人） */
    UserCouponPO queryUserCoupon(@Param("userCouponId") Long userCouponId, @Param("userId") String userId);

    /** 核销：UNUSED → USED + 回写订单号，命中返回 1 */
    int markUsed(@Param("userCouponId") Long userCouponId, @Param("orderNo") String orderNo);

}
