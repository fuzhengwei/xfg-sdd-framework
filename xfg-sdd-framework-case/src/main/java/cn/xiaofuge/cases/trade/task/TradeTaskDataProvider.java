package cn.xiaofuge.cases.trade.task;

import cn.bugstack.wrench.task.job.model.TaskScheduleVO;
import cn.bugstack.wrench.task.job.provider.ITaskDataProvider;
import cn.xiaofuge.cases.IDeliveryCaseService;
import cn.xiaofuge.cases.IPayNotifyCaseService;
import cn.xiaofuge.cases.ITradeOrderCaseService;
import cn.xiaofuge.domain.trade.model.aggregate.OrderAggregate;
import cn.xiaofuge.domain.trade.model.entity.DeliveryCommandEntity;
import cn.xiaofuge.domain.trade.service.IOrderService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 交易任务数据提供者（wrench task-job 定时任务，确保交易最终一致性）
 * <p>
 * 任务 1 超时关单：扫描超时未支付订单，复用取消订单用例（状态断言 + Redis/DB 库存回补）；
 * 任务 2 发货补偿：扫描已支付未发货订单，重触发发货树（发货幂等可重入），
 *           兜底 MQ 丢失 / 支付回调同步发货失败 / 消费异常场景；
 * 任务 3 支付通知重试：扫描处理失败的留痕回调（pay_notify_task），指数退避重试回调树，
 *           兜底渠道回调丢失（网络抖动/验签暂态失败）且渠道侧不再重发的场景。
 */
@Slf4j
@Component
public class TradeTaskDataProvider implements ITaskDataProvider {

    /** 超时未支付订单自动关单 */
    private static final long TASK_ID_ORDER_TIMEOUT_CANCEL = 1L;

    /** 已支付未发货订单补偿发货 */
    private static final long TASK_ID_DELIVERY_COMPENSATE = 2L;

    /** 支付通知留痕重试（回调树重放） */
    private static final long TASK_ID_PAY_NOTIFY_RETRY = 3L;

    private static final int SCAN_LIMIT = 100;

    @Resource
    private IOrderService orderService;

    @Resource
    private ITradeOrderCaseService tradeOrderCaseService;

    @Resource
    private IDeliveryCaseService deliveryCaseService;

    @Resource
    private IPayNotifyCaseService payNotifyCaseService;

    @Value("${trade.job.order-timeout-cancel-cron:0 */5 * * * ?}")
    private String orderTimeoutCancelCron;

    @Value("${trade.job.order-timeout-minutes:30}")
    private int orderTimeoutMinutes;

    @Value("${trade.job.delivery-compensate-cron:0 */2 * * * ?}")
    private String deliveryCompensateCron;

    @Value("${trade.job.pay-notify-retry-cron:30 */1 * * * ?}")
    private String payNotifyRetryCron;

    @Override
    public List<TaskScheduleVO> queryAllValidTaskSchedule() {
        List<TaskScheduleVO> tasks = new ArrayList<>();

        TaskScheduleVO timeoutCancel = new TaskScheduleVO();
        timeoutCancel.setId(TASK_ID_ORDER_TIMEOUT_CANCEL);
        timeoutCancel.setDescription("超时未支付订单自动关单（库存回补一致性兜底）");
        timeoutCancel.setCronExpression(orderTimeoutCancelCron);
        timeoutCancel.setTaskParam(String.valueOf(orderTimeoutMinutes));
        timeoutCancel.setTaskLogic(this::execOrderTimeoutCancel);
        tasks.add(timeoutCancel);

        TaskScheduleVO deliveryCompensate = new TaskScheduleVO();
        deliveryCompensate.setId(TASK_ID_DELIVERY_COMPENSATE);
        deliveryCompensate.setDescription("已支付未发货订单补偿发货（MQ 丢失/发货失败一致性兜底）");
        deliveryCompensate.setCronExpression(deliveryCompensateCron);
        deliveryCompensate.setTaskLogic(this::execDeliveryCompensate);
        tasks.add(deliveryCompensate);

        TaskScheduleVO payNotifyRetry = new TaskScheduleVO();
        payNotifyRetry.setId(TASK_ID_PAY_NOTIFY_RETRY);
        payNotifyRetry.setDescription("支付通知留痕重试（回调处理失败指数退避重放回调树）");
        payNotifyRetry.setCronExpression(payNotifyRetryCron);
        payNotifyRetry.setTaskLogic(this::execPayNotifyRetry);
        tasks.add(payNotifyRetry);

        return tasks;
    }

    @Override
    public List<Long> queryAllInvalidTaskScheduleIds() {
        // 任务配置静态内置于本提供者，不存在失效任务
        return List.of();
    }

    /**
     * 超时关单：复用取消订单用例（本人语义传订单归属 userId，聚合根状态断言挡非待支付单）
     */
    private void execOrderTimeoutCancel() {
        List<OrderAggregate> orders = orderService.queryTimeoutUnpaidOrderList(orderTimeoutMinutes);
        if (orders.isEmpty()) {
            return;
        }
        log.info("定时任务-超时关单扫描. timeoutMinutes={} count={}", orderTimeoutMinutes, orders.size());
        int closed = 0;
        for (OrderAggregate order : orders) {
            try {
                tradeOrderCaseService.cancelOrder(order.getOrderNo(), order.getUserId());
                closed++;
            } catch (Exception e) {
                log.error("定时任务-超时关单失败（下轮重试）. orderNo={}", order.getOrderNo(), e);
            }
        }
        log.info("定时任务-超时关单完成. scanned={} closed={}", orders.size(), closed);
    }

    /**
     * 发货补偿：重触发发货树（LoadOrderNode PAID 断言 + 发货幂等挡重复出码）
     */
    private void execDeliveryCompensate() {
        List<OrderAggregate> orders = orderService.queryPaidUnDeliveredOrderList(SCAN_LIMIT);
        if (orders.isEmpty()) {
            return;
        }
        log.info("定时任务-发货补偿扫描. count={}", orders.size());
        int delivered = 0;
        for (OrderAggregate order : orders) {
            try {
                deliveryCaseService.deliver(DeliveryCommandEntity.builder().orderNo(order.getOrderNo()).build());
                delivered++;
            } catch (Exception e) {
                log.error("定时任务-补偿发货失败（下轮重试）. orderNo={}", order.getOrderNo(), e);
            }
        }
        log.info("定时任务-发货补偿完成. scanned={} delivered={}", orders.size(), delivered);
    }

    /**
     * 支付通知重试：扫描 pay_notify_task 待重试记录，重放回调树（留痕/重试编排收口在用例层）
     */
    private void execPayNotifyRetry() {
        payNotifyCaseService.retryWaitingNotifyTasks();
    }

}
