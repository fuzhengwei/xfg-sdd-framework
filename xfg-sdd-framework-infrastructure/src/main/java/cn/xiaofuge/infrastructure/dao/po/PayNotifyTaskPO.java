package cn.xiaofuge.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 支付通知留痕与重试任务 PO（pay_notify_task 表）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PayNotifyTaskPO {

    private Long id;

    private String channelCode;

    private String payload;

    private String headers;

    /** 0待处理/重试 1成功 2失败放弃 */
    private Integer status;

    private Integer retryCount;

    private Date nextRetryTime;

    private String errorMsg;

    private Date createTime;

    private Date updateTime;

}
