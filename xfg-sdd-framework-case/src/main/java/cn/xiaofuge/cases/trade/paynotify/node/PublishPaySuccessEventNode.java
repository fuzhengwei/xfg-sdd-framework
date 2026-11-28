package cn.xiaofuge.cases.trade.paynotify.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.xiaofuge.cases.IDeliveryCaseService;
import cn.xiaofuge.cases.trade.paynotify.AbstractPayNotifyCaseSupport;
import cn.xiaofuge.cases.trade.paynotify.factory.DefaultPayNotifyCaseFactory;
import cn.xiaofuge.domain.payment.model.entity.NotifyResultEntity;
import cn.xiaofuge.domain.payment.model.entity.PayNotifyCommandEntity;
import cn.xiaofuge.domain.product.model.valobj.DeliveryTypeEnumVO;
import cn.xiaofuge.domain.trade.adapter.port.IOrderEventPort;
import cn.xiaofuge.domain.trade.model.aggregate.OrderAggregate;
import cn.xiaofuge.domain.trade.model.entity.DeliveryCommandEntity;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 支付成功事件分发节点 —— 流程终点
 * <p>
 * MQ 启用且投递成功：事件由 trigger/listener 异步消费触发发货（削峰解耦）；
 * MQ 未启用或投递失败：同步兜底直调发货树（虚拟商品），保证链路不断；
 * 物流商品无需自动发货（标记待发货走线下履约）。
 */
@Slf4j
@Service("payNotifyPublishPaySuccessEventNode")
public class PublishPaySuccessEventNode extends AbstractPayNotifyCaseSupport {

    @Resource
    private IOrderEventPort orderEventPort;

    @Resource
    private IDeliveryCaseService deliveryCaseService;

    @Override
    protected NotifyResultEntity doApply(PayNotifyCommandEntity requestParameter,
                                         DefaultPayNotifyCaseFactory.DynamicContext dynamicContext) throws Exception {
        OrderAggregate order = dynamicContext.getOrder();
        var notify = dynamicContext.getNotifyResult();

        // 1. 物流商品无需自动发货（线下履约），直接应答渠道
        if (DeliveryTypeEnumVO.EXPRESS.getCode().equals(order.getDeliveryType())) {
            log.info("支付回调-物流订单待发货. orderNo={}", order.getOrderNo());
            return notify;
        }

        // 2. 发布支付成功事件（MQ 未启用/投递失败返回 false，转同步兜底）
        boolean published = orderEventPort.publishPaySuccess(
                order.getOrderNo(), order.getPayMerchantOrderId(), order.getUserId());
        if (published) {
            log.info("支付回调-支付成功事件已投递MQ，由监听器异步触发发货. orderNo={}", order.getOrderNo());
            return notify;
        }

        // 3. 同步兜底：直调发货树（幂等；失败不阻断回调应答，告警待人工补发）
        try {
            deliveryCaseService.deliver(DeliveryCommandEntity.builder().orderNo(order.getOrderNo()).build());
        } catch (AppException e) {
            log.error("支付回调同步发货失败（告警待人工补发）. orderNo={} code={}", order.getOrderNo(), e.getCode(), e);
        }

        // 流程终点：返回解析结果供渠道应答
        return notify;
    }

    @Override
    public StrategyHandler<PayNotifyCommandEntity, DefaultPayNotifyCaseFactory.DynamicContext, NotifyResultEntity> get(
            PayNotifyCommandEntity requestParameter, DefaultPayNotifyCaseFactory.DynamicContext dynamicContext) {
        return defaultStrategyHandler;
    }

}
