package cn.xiaofuge.domain.trade.service;

import cn.xiaofuge.domain.trade.model.aggregate.OrderAggregate;
import cn.xiaofuge.domain.trade.model.entity.CreateOrderCommandEntity;
import cn.xiaofuge.domain.trade.model.valobj.OrderAmountValObj;

import java.util.List;

/**
 * 订单领域服务接口
 */
public interface IOrderService {

    /**
     * 执行价格责任链（Spring List 注入按 order 排序），产出金额三元组
     */
    OrderAmountValObj calculatePrice(String userId, int unitPrice, int count);

    /**
     * 价格责任链计算（含用券；userCouponId 为 null 等价于不带券）
     */
    OrderAmountValObj calculatePrice(String userId, int unitPrice, int count, Long userCouponId);

    /**
     * 创建订单（含子单快照/流转日志/DB 权威扣库存，仓储事务内完成）
     */
    OrderAggregate createOrder(CreateOrderCommandEntity command);

    /**
     * 支付成功流转：CREATED → PAID（幂等，重复回调返回 changed=false）
     */
    OrderAggregate markOrderPaid(String orderNo, String channelCode, String payMerchantOrderId, String operator);

    /**
     * 取消待支付订单（仅本人可取消，状态断言在聚合根）
     */
    OrderAggregate cancelOrder(String orderNo, String userId);

    /**
     * 按订单号查聚合（含子单）；不存在返回 null
     */
    OrderAggregate queryByOrderNo(String orderNo);

    /**
     * 按订单号查聚合（含归属校验）；不存在或非本人返回 null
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
     * 超时未支付订单扫描（定时关单一致性兜底）
     */
    List<OrderAggregate> queryTimeoutUnpaidOrderList(int timeoutMinutes);

    /**
     * 已支付未发货订单扫描（发货补偿一致性兜底）
     */
    List<OrderAggregate> queryPaidUnDeliveredOrderList(int limit);

}
