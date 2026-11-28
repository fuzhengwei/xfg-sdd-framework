package cn.xiaofuge.cases;

import cn.xiaofuge.domain.payment.model.entity.NotifyResultEntity;
import cn.xiaofuge.domain.payment.model.entity.PayNotifyCommandEntity;

/**
 * 支付回调用例服务接口（免登录入口）
 */
public interface IPayNotifyCaseService {

    /**
     * 渠道回调：留痕落库 → 验签解析 → 支付单幂等流转 → 订单流转 → 触发发货；
     * 失败落重试任务（定时任务指数退避重试），异常继续抛出由渠道侧重试兜底
     */
    NotifyResultEntity payNotify(PayNotifyCommandEntity command);

    /**
     * 定时任务入口：扫描待重试通知任务（WAITING 且到达 next_retry_time）重新执行回调树；
     * 单条失败指数退避（1/2/4/8/16 分钟），超过上限标记失败放弃
     */
    void retryWaitingNotifyTasks();

}
