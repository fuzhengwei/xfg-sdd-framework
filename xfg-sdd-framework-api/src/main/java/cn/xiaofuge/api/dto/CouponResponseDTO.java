package cn.xiaofuge.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 优惠券响应 DTO（可领列表）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CouponResponseDTO {

    private Long couponId;

    private String couponName;

    /** 抵扣金额（分） */
    private Integer deductAmount;

    /** 使用门槛（分，0=无门槛） */
    private Integer minSpend;

    private Integer totalCount;

    private Integer issuedCount;

    private Date validStart;

    private Date validEnd;

}
