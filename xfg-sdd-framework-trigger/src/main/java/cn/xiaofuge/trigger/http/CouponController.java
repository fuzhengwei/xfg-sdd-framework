package cn.xiaofuge.trigger.http;

import cn.xiaofuge.api.dto.CouponResponseDTO;
import cn.xiaofuge.api.dto.UserCouponResponseDTO;
import cn.xiaofuge.api.response.Response;
import cn.xiaofuge.domain.trade.model.entity.CouponEntity;
import cn.xiaofuge.domain.trade.model.entity.UserCouponEntity;
import cn.xiaofuge.domain.trade.model.valobj.UserCouponStatusEnumVO;
import cn.xiaofuge.domain.trade.service.ICouponService;
import cn.xiaofuge.types.common.AuthContext;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 优惠券接口（满减）：可领列表 / 领券 / 我的券
 * <p>
 * 领券防超发（DB 条件更新）；用券在下单接口传 userCouponId，
 * 券校验失败拒绝下单，核销随下单成功闭环。
 */
@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/trade/coupon")
public class CouponController {

    @Resource
    private ICouponService couponService;

    /**
     * 可领取券列表
     * 调试：GET /api/v1/trade/coupon/list
     */
    @GetMapping("/list")
    public Response<List<CouponResponseDTO>> list(@RequestParam(value = "limit", defaultValue = "20") int limit) {
        try {
            List<CouponResponseDTO> list = couponService.queryAvailable(limit)
                    .stream().map(this::toCouponResponse).toList();
            return buildSuccess(list);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 领券
     * 调试：POST /api/v1/trade/coupon/receive?couponId=1
     */
    @PostMapping("/receive")
    public Response<CouponResponseDTO> receive(@RequestParam("couponId") Long couponId) {
        try {
            String userId = AuthContext.getUserId();
            CouponEntity coupon = couponService.receive(userId, couponId);
            log.info("领券完成. userId={} couponId={}", userId, couponId);
            return buildSuccess(toCouponResponse(coupon));
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 我的券列表（status 可选：0未使用 1已使用 2已过期）
     */
    @GetMapping("/mine")
    public Response<List<UserCouponResponseDTO>> mine(
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        try {
            UserCouponStatusEnumVO statusCode = status == null ? null : UserCouponStatusEnumVO.valueOfCode(status);
            List<UserCouponResponseDTO> list = couponService.queryMine(AuthContext.getUserId(), statusCode, limit)
                    .stream().map(this::toUserCouponResponse).toList();
            return buildSuccess(list);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    private CouponResponseDTO toCouponResponse(CouponEntity coupon) {
        return CouponResponseDTO.builder()
                .couponId(coupon.getId())
                .couponName(coupon.getCouponName())
                .deductAmount(coupon.getDeductAmount())
                .minSpend(coupon.getMinSpend())
                .totalCount(coupon.getTotalCount())
                .issuedCount(coupon.getIssuedCount())
                .validStart(coupon.getValidStart())
                .validEnd(coupon.getValidEnd())
                .build();
    }

    private UserCouponResponseDTO toUserCouponResponse(UserCouponEntity userCoupon) {
        return UserCouponResponseDTO.builder()
                .userCouponId(userCoupon.getId())
                .couponId(userCoupon.getCouponId())
                .couponName(userCoupon.getCouponName())
                .deductAmount(userCoupon.getDeductAmount())
                .minSpend(userCoupon.getMinSpend())
                .status(userCoupon.getStatus() == null ? null : userCoupon.getStatus().getCode())
                .statusDesc(userCoupon.getStatus() == null ? null : userCoupon.getStatus().getDesc())
                .receiveTime(userCoupon.getReceiveTime())
                .useTime(userCoupon.getUseTime())
                .usedOrderNo(userCoupon.getUsedOrderNo())
                .build();
    }

    private <T> Response<T> buildSuccess(T data) {
        return Response.<T>builder()
                .code(ResponseCode.SUCCESS.getCode())
                .info(ResponseCode.SUCCESS.getInfo())
                .data(data)
                .build();
    }

    private <T> Response<T> buildErrorResponse(Exception e) {
        if (e instanceof AppException appException) {
            return Response.<T>builder()
                    .code(appException.getCode())
                    .info(appException.getInfo())
                    .build();
        }
        log.error("优惠券接口未知异常", e);
        return Response.<T>builder()
                .code(ResponseCode.UN_ERROR.getCode())
                .info(ResponseCode.UN_ERROR.getInfo())
                .build();
    }

}
