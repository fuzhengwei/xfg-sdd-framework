package cn.xiaofuge.domain.trade.adapter.repository;

import cn.xiaofuge.domain.trade.model.aggregate.OrderAggregate;
import cn.xiaofuge.domain.trade.model.entity.DeliveryRecordEntity;
import cn.xiaofuge.domain.trade.model.entity.OrderLogEntity;

import java.util.List;

/**
 * 订单仓储接口（domain 定义，infrastructure 实现）
 */
public interface IOrderRepository {

    /**
     * 保存订单（含子单、流转日志、DB 权威扣库存），事务内完成；返回自增主键
     */
    Long saveOrder(OrderAggregate order);

    /**
     * 按订单号查聚合（含子单）；不存在返回 null
     */
    OrderAggregate queryByOrderNo(String orderNo);

    /**
     * 按订单号查聚合（含子单），并做归属校验；不存在或非本人返回 null
     */
    OrderAggregate queryByOrderNoAndUser(String orderNo, String userId);

    /**
     * 我的订单分页
     */
    List<OrderAggregate> queryPageByUser(String userId, int page, int size);

    /**
     * 全量订单分页（管理侧）
     */
    List<OrderAggregate> queryPageAll(int page, int size);

    /**
     * 状态流转更新（乐观幂等）：仅当当前状态等于 expectStatus 时生效
     *
     * @return true 更新生效；false 幂等跳过（状态已流转）
     */
    boolean updateStatus(String orderNo, cn.xiaofuge.domain.trade.model.valobj.OrderStatusEnumVO expectStatus,
                         cn.xiaofuge.domain.trade.model.valobj.OrderStatusEnumVO targetStatus,
                         java.util.Date eventTime);

    /**
     * 回写支付信息（渠道编码/商户单号/支付时间）
     */
    void updatePayInfo(String orderNo, String channelCode, String payMerchantOrderId, java.util.Date payTime);

    /**
     * 写状态流转日志
     */
    void saveOrderLog(OrderLogEntity log);

    /**
     * 保存发货记录
     */
    void saveDeliveryRecord(DeliveryRecordEntity record);

    /**
     * 按订单号查发货记录
     */
    List<DeliveryRecordEntity> queryDeliveryRecords(Long orderId);

    /**
     * 超时未支付订单扫描（定时关单）：CREATED 且 create_time 早于 now-timeoutMinutes（DB 端计算）
     */
    List<OrderAggregate> queryTimeoutUnpaidOrderList(int timeoutMinutes, int limit);

    /**
     * 已支付未发货订单扫描（发货补偿）：PAID 且无生效发货记录
     */
    List<OrderAggregate> queryPaidUnDeliveredOrderList(int limit);

}
