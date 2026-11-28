package cn.xiaofuge.domain.trade.model.entity;

import cn.xiaofuge.domain.trade.model.valobj.OrderStatusEnumVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 订单状态流转日志实体（对齐 ruoyi TradeOrderLogDO）
 * <p>
 * 追溯谁在何时把订单从 A 状态推到 B 状态。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class OrderLogEntity {

    /** 订单 ID */
    private Long orderId;

    /** 前置状态（OrderStatusEnumVO.code，首笔为 null） */
    private Integer fromStatus;

    /** 目标状态（OrderStatusEnumVO.code） */
    private Integer toStatus;

    /** 操作人（用户 ID / SYSTEM / CHANNEL:{渠道}） */
    private String operator;

    /** 事件描述（如 PAY_SUCCESS / CANCEL / DELIVER） */
    private String event;

    /** 流转时间 */
    private Date createTime;

    public static OrderLogEntity of(Long orderId, OrderStatusEnumVO from, OrderStatusEnumVO to,
                                    String operator, String event) {
        return OrderLogEntity.builder()
                .orderId(orderId)
                .fromStatus(from == null ? null : from.getCode())
                .toStatus(to.getCode())
                .operator(operator)
                .event(event)
                .createTime(new Date())
                .build();
    }

}
