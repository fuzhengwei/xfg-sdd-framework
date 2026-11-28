package cn.xiaofuge.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 优惠券 PO（coupon 表）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CouponPO {

    /** 券 ID */
    private Long id;

    /** 券名称 */
    private String couponName;

    /** 抵扣金额（分） */
    private Integer deductAmount;

    /** 使用门槛（分，0=无门槛） */
    private Integer minSpend;

    /** 发放总量 */
    private Integer totalCount;

    /** 已发放数量 */
    private Integer issuedCount;

    /** 生效时间 */
    private Date validStart;

    /** 失效时间 */
    private Date validEnd;

    /** ENABLE 发放中 / DISABLE 停发 */
    private String status;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;

}
