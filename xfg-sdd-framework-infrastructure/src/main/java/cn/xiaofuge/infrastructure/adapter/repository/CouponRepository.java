package cn.xiaofuge.infrastructure.adapter.repository;

import cn.xiaofuge.domain.trade.adapter.repository.ICouponRepository;
import cn.xiaofuge.domain.trade.model.entity.CouponEntity;
import cn.xiaofuge.domain.trade.model.entity.UserCouponEntity;
import cn.xiaofuge.domain.trade.model.valobj.UserCouponStatusEnumVO;
import cn.xiaofuge.infrastructure.dao.ICouponDao;
import cn.xiaofuge.infrastructure.dao.po.CouponPO;
import cn.xiaofuge.infrastructure.dao.po.UserCouponPO;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.text.SimpleDateFormat;
import java.util.Date;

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
    @Transactional(rollbackFor = Exception.class)
    public boolean receiveCoupon(String userId, Long couponId) {
        // 1. 先写用户持券记录：uk_user_coupon(user_id, coupon_id) 唯一索引挡重复领取（不虚耗库存配额）
        try {
            couponDao.insertUserCoupon(userId, couponId);
        } catch (DuplicateKeyException e) {
            log.info("用户重复领券. userId={} couponId={}", userId, couponId);
            throw new AppException(ResponseCode.COUPON_REPEAT.getCode(), ResponseCode.COUPON_REPEAT.getInfo());
        }
        // 2. 再条件更新发放计数（防超发），未命中抛异常由事务回滚上面的持券写入
        int changed = couponDao.increaseIssuedCount(couponId);
        if (changed != 1) {
            throw new AppException(ResponseCode.COUPON_NOT_AVAILABLE.getCode(), "优惠券已领完或停发");
        }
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

    /* ==================== 管理端（优惠券管理面板） ==================== */

    @Override
    public List<CouponEntity> queryPageAll(int page, int size, String keyword, String status) {
        return couponDao.queryPageAll((Math.max(page, 1) - 1) * Math.max(size, 1), Math.max(size, 1),
                        keyword == null || keyword.isBlank() ? null : keyword.trim(),
                        status == null || status.isBlank() ? null : status.trim())
                .stream().map(this::toEntity).toList();
    }

    @Override
    public long countPageAll(String keyword, String status) {
        return couponDao.countPageAll(keyword == null || keyword.isBlank() ? null : keyword.trim(),
                status == null || status.isBlank() ? null : status.trim());
    }

    @Override
    public CouponEntity create(CouponEntity coupon) {
        CouponPO po = CouponPO.builder()
                .couponName(coupon.getCouponName())
                .deductAmount(coupon.getDeductAmount())
                .minSpend(coupon.getMinSpend() == null ? 0 : coupon.getMinSpend())
                .totalCount(coupon.getTotalCount())
                .validStart(coupon.getValidStart())
                .validEnd(coupon.getValidEnd())
                .build();
        // 9 位券 ID：yyMMddHH(8 位日期+小时) + 1 位随机；运营可从 ID 直接读出创建时间，
        // 同时避免自增 ID 向用户暴露发券量。PK 冲突（同小时随机撞号）自动换号重试。
        for (int attempt = 0; attempt < 10; attempt++) {
            po.setId(nextCouponId());
            try {
                couponDao.insert(po);
                return queryCouponById(po.getId());
            } catch (DuplicateKeyException e) {
                log.warn("券 ID 撞号重试. id={} attempt={}", po.getId(), attempt + 1);
            }
        }
        throw new AppException(ResponseCode.UN_ERROR.getCode(), "券 ID 生成冲突，请稍后重试");
    }

    /** 下一券 ID：yyMMddHH(8 位) + 1 位随机 → 9 位数字（同小时 10 个号位，撞号由调用方重试消化） */
    private Long nextCouponId() {
        String base = new SimpleDateFormat("yyMMddHH").format(new Date());
        return Long.parseLong(base + ThreadLocalRandom.current().nextInt(10));
    }

    @Override
    public CouponEntity update(CouponEntity coupon) {
        CouponPO po = CouponPO.builder()
                .id(coupon.getId())
                .couponName(coupon.getCouponName())
                .deductAmount(coupon.getDeductAmount())
                .minSpend(coupon.getMinSpend())
                .totalCount(coupon.getTotalCount())
                .validStart(coupon.getValidStart())
                .validEnd(coupon.getValidEnd())
                .build();
        couponDao.updateCoupon(po);
        return queryCouponById(coupon.getId());
    }

    @Override
    public boolean updateStatus(Long couponId, String status) {
        return couponDao.updateStatus(couponId, status) == 1;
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
                .usedCount(po.getUsedCount())
                .createTime(po.getCreateTime())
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
