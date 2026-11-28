package cn.xiaofuge.infrastructure.adapter.repository;

import cn.xiaofuge.domain.trade.adapter.repository.ICouponRepository;
import cn.xiaofuge.domain.trade.model.entity.CouponEntity;
import cn.xiaofuge.domain.trade.model.entity.UserCouponEntity;
import cn.xiaofuge.domain.trade.model.valobj.UserCouponStatusEnumVO;
import cn.xiaofuge.infrastructure.dao.ICouponDao;
import cn.xiaofuge.infrastructure.dao.po.CouponPO;
import cn.xiaofuge.infrastructure.dao.po.UserCouponPO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 优惠券仓储实现（适配 coupon/user_coupon 表）
 * <p>
 * 领券防超发与用券核销均为 DB 条件更新（乐观幂等），并发安全交由数据库行锁保证。
 */
@Slf4j
@Component
public class CouponRepository implements ICouponRepository {

    /** 券列表默认条数 */
    private static final int DEFAULT_COUPON_LIMIT = 50;

    @Resource
    private ICouponDao couponDao;

    @Override
    public CouponEntity queryCouponById(Long couponId) {
        return toEntity(couponDao.queryCouponById(couponId));
    }

    @Override
    public List<CouponEntity> queryAvailableCoupons(int limit) {
        return couponDao.queryAvailableCoupons(Math.min(Math.max(limit, 1), DEFAULT_COUPON_LIMIT))
                .stream().map(this::toEntity).toList();
    }

    @Override
    public boolean receiveCoupon(String userId, Long couponId) {
        // 先条件更新发放计数（防超发），命中才发用户券
        int changed = couponDao.increaseIssuedCount(couponId);
        if (changed != 1) {
            return false;
        }
        couponDao.insertUserCoupon(userId, couponId);
        return true;
    }

    @Override
    public List<UserCouponEntity> queryByUser(String userId, UserCouponStatusEnumVO statusCode, int limit) {
        return couponDao.queryByUser(userId,
                        statusCode == null ? null : statusCode.getCode(),
                        Math.min(Math.max(limit, 1), 100))
                .stream().map(this::toEntity).toList();
    }

    @Override
    public UserCouponEntity queryUserCoupon(Long userCouponId, String userId) {
        return toEntity(couponDao.queryUserCoupon(userCouponId, userId));
    }

    @Override
    public boolean markUsed(Long userCouponId, String orderNo) {
        return couponDao.markUsed(userCouponId, orderNo) == 1;
    }

    private CouponEntity toEntity(CouponPO po) {
        if (po == null) {
            return null;
        }
        return CouponEntity.builder()
                .id(po.getId())
                .couponName(po.getCouponName())
                .deductAmount(po.getDeductAmount())
                .minSpend(po.getMinSpend())
                .totalCount(po.getTotalCount())
                .issuedCount(po.getIssuedCount())
                .validStart(po.getValidStart())
                .validEnd(po.getValidEnd())
                .status(po.getStatus())
                .build();
    }

    private UserCouponEntity toEntity(UserCouponPO po) {
        if (po == null) {
            return null;
        }
        return UserCouponEntity.builder()
                .id(po.getId())
                .userId(po.getUserId())
                .couponId(po.getCouponId())
                .status(UserCouponStatusEnumVO.valueOfCode(po.getStatus()))
                .receiveTime(po.getReceiveTime())
                .useTime(po.getUseTime())
                .usedOrderNo(po.getUsedOrderNo())
                .couponName(po.getCouponName())
                .deductAmount(po.getDeductAmount())
                .minSpend(po.getMinSpend())
                .build();
    }

}
