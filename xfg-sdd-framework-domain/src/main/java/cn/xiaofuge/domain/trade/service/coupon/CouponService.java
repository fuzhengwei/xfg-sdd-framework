package cn.xiaofuge.domain.trade.service.coupon;

import cn.xiaofuge.domain.trade.adapter.repository.ICouponRepository;
import cn.xiaofuge.domain.trade.model.entity.CouponEntity;
import cn.xiaofuge.domain.trade.model.entity.UserCouponEntity;
import cn.xiaofuge.domain.trade.model.valobj.UserCouponStatusEnumVO;
import cn.xiaofuge.domain.trade.service.ICouponService;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 优惠券领域服务实现（内聚分包 service/coupon）
 * <p>
 * 领券防超发由仓储条件更新（issued_count &lt; total_count）保证并发安全。
 */
@Slf4j
@Service
public class CouponService implements ICouponService {

    private static final int DEFAULT_LIMIT = 20;

    @Resource
    private ICouponRepository couponRepository;

    @Override
    public CouponEntity receive(String userId, Long couponId) {
        CouponEntity coupon = couponRepository.queryCouponById(couponId);
        if (coupon == null) {
            throw new AppException(ResponseCode.COUPON_NOT_EXIST.getCode(), ResponseCode.COUPON_NOT_EXIST.getInfo());
        }
        boolean received = couponRepository.receiveCoupon(userId, couponId);
        if (!received) {
            throw new AppException(ResponseCode.COUPON_NOT_AVAILABLE.getCode(), "优惠券已领完或停发");
        }
        log.info("用户领券成功. userId={} couponId={} couponName={}", userId, couponId, coupon.getCouponName());
        return coupon;
    }

    @Override
    public List<CouponEntity> queryAvailable(int limit) {
        return couponRepository.queryAvailableCoupons(limit <= 0 ? DEFAULT_LIMIT : limit);
    }

    @Override
    public List<UserCouponEntity> queryMine(String userId, UserCouponStatusEnumVO status, int limit) {
        return couponRepository.queryByUser(userId, status, limit <= 0 ? DEFAULT_LIMIT : limit);
    }

}
