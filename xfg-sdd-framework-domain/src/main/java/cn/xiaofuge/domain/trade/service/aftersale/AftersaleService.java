package cn.xiaofuge.domain.trade.service.aftersale;

import cn.xiaofuge.domain.trade.adapter.port.IOrderNoGeneratorPort;
import cn.xiaofuge.domain.trade.adapter.repository.IAftersaleRepository;
import cn.xiaofuge.domain.trade.adapter.repository.IOrderRepository;
import cn.xiaofuge.domain.trade.model.aggregate.OrderAggregate;
import cn.xiaofuge.domain.trade.model.entity.AftersaleEntity;
import cn.xiaofuge.domain.trade.model.valobj.AftersaleStatusEnumVO;
import cn.xiaofuge.domain.trade.model.valobj.OrderStatusEnumVO;
import cn.xiaofuge.domain.trade.service.IAftersaleService;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

/**
 * 售后领域服务实现（仅退款；内聚分包 service/aftersale）
 * <p>
 * 状态机：APPLY → SUCCESS（退款成功闭环）/ FAILED（渠道拒绝/异常，可重新申请）；
 * 订单 REFUNDED 流转收口在 markSuccess（PAID/DELIVERED → REFUNDED，聚合根断言 + 条件更新幂等）。
 * 渠道退款执行属 payment 域，由 case 编排协调（跨域不内聚在本服务）。
 */
@Slf4j
@Service
public class AftersaleService implements IAftersaleService {

    /** 售后单号前缀 */
    private static final String AFTER_SALE_NO_PREFIX = "AS";

    /** 售后单查询默认条数 */
    private static final int DEFAULT_QUERY_LIMIT = 20;

    @Resource
    private IAftersaleRepository aftersaleRepository;

    @Resource
    private IOrderRepository orderRepository;

    @Resource
    private IOrderNoGeneratorPort orderNoGeneratorPort;

    /** 用户售后单查询条数上限（可配置） */
    @Value("${trade.aftersale.query-limit:20}")
    private int queryLimit;

    @Override
    public AftersaleEntity apply(String userId, String orderNo, String reason) {
        // 订单归属与状态校验（防越权/防非法状态退款）
        OrderAggregate order = orderRepository.queryByOrderNoAndUser(orderNo, userId);
        if (order == null) {
            throw new AppException(ResponseCode.ORDER_NOT_EXIST.getCode(), ResponseCode.ORDER_NOT_EXIST.getInfo());
        }
        if (order.getStatus() != OrderStatusEnumVO.PAID && order.getStatus() != OrderStatusEnumVO.DELIVERED) {
            throw new AppException(ResponseCode.ORDER_STATUS_ERROR.getCode(),
                    ResponseCode.ORDER_STATUS_ERROR.getInfo() + "（当前: " + order.getStatus().getDesc() + "，操作: 申请退款）");
        }

        // 防重复申请：同一订单同一时刻仅一张处理中售后单（历史 FAILED/REJECT 可重新申请）
        AftersaleEntity applying = aftersaleRepository.queryApplyingByOrderNo(orderNo);
        if (applying != null) {
            throw new AppException(ResponseCode.AFTER_SALE_REPEAT.getCode(), ResponseCode.AFTER_SALE_REPEAT.getInfo());
        }

        // 退款额 = 订单应付额（整单退款；分摊/部分退款远期扩展）
        AftersaleEntity aftersale = AftersaleEntity.builder()
                .afterSaleNo(orderNoGeneratorPort.nextNo(AFTER_SALE_NO_PREFIX))
                .orderNo(orderNo)
                .userId(userId)
                .refundAmount(order.getAmount().getPayPrice())
                .reason(reason)
                .status(AftersaleStatusEnumVO.APPLY)
                .build();
        AftersaleEntity saved = aftersaleRepository.save(aftersale);
        log.info("售后单申请落单. afterSaleNo={} orderNo={} userId={} refundAmount={}",
                saved.getAfterSaleNo(), orderNo, userId, saved.getRefundAmount());
        return saved;
    }

    @Override
    public void markSuccess(String afterSaleNo, String refundNo) {
        AftersaleEntity aftersale = aftersaleRepository.queryByAfterSaleNo(afterSaleNo);
        if (aftersale == null) {
            throw new AppException(ResponseCode.AFTER_SALE_NOT_EXIST.getCode(), ResponseCode.AFTER_SALE_NOT_EXIST.getInfo());
        }
        // 幂等：已 SUCCESS 直接放行（重复回调/重复编排）
        if (aftersale.getStatus() == AftersaleStatusEnumVO.SUCCESS) {
            log.info("售后单已退款，幂等跳过. afterSaleNo={}", afterSaleNo);
            return;
        }

        aftersaleRepository.markSuccess(afterSaleNo, refundNo);

        // 订单流转 REFUNDED（PAID/DELIVERED → REFUNDED，条件更新幂等）
        OrderAggregate order = orderRepository.queryByOrderNo(aftersale.getOrderNo());
        if (order != null && order.getStatus() != OrderStatusEnumVO.REFUNDED) {
            OrderStatusEnumVO expect = order.getStatus() == OrderStatusEnumVO.PAID
                    ? OrderStatusEnumVO.PAID : OrderStatusEnumVO.DELIVERED;
            boolean changed = orderRepository.updateStatus(aftersale.getOrderNo(), expect,
                    OrderStatusEnumVO.REFUNDED, new Date());
            log.info("订单退款流转. orderNo={} {} -> REFUNDED changed={}", aftersale.getOrderNo(), expect, changed);
        }
        log.info("售后单退款成功闭环. afterSaleNo={} refundNo={}", afterSaleNo, refundNo);
    }

    @Override
    public void markProcessing(String afterSaleNo, String refundNo) {
        AftersaleEntity aftersale = aftersaleRepository.queryByAfterSaleNo(afterSaleNo);
        if (aftersale == null) {
            throw new AppException(ResponseCode.AFTER_SALE_NOT_EXIST.getCode(), ResponseCode.AFTER_SALE_NOT_EXIST.getInfo());
        }
        // 幂等：已 SUCCESS（同步终态先到）/已 PROCESSING 直接放行（重复编排）
        if (aftersale.getStatus() == AftersaleStatusEnumVO.SUCCESS
                || aftersale.getStatus() == AftersaleStatusEnumVO.PROCESSING) {
            log.info("售后单已{}，幂等跳过. afterSaleNo={}",
                    aftersale.getStatus() == AftersaleStatusEnumVO.SUCCESS ? "退款" : "在退款中", afterSaleNo);
            return;
        }
        aftersaleRepository.markProcessing(afterSaleNo, refundNo);
        log.info("售后单退款受理，等待渠道终态. afterSaleNo={} channelRefundNo={}", afterSaleNo, refundNo);
    }

    @Override
    public void markFailed(String afterSaleNo, String failReason) {
        aftersaleRepository.markFailed(afterSaleNo, failReason);
        log.warn("售后单退款失败留痕. afterSaleNo={} reason={}", afterSaleNo, failReason);
    }

    @Override
    public AftersaleEntity queryByAfterSaleNo(String afterSaleNo) {
        return aftersaleRepository.queryByAfterSaleNo(afterSaleNo);
    }

    @Override
    public List<AftersaleEntity> queryByUserId(String userId, int limit) {
        return aftersaleRepository.queryByUserId(userId, Math.min(limit <= 0 ? DEFAULT_QUERY_LIMIT : limit, queryLimit));
    }

    @Override
    public List<AftersaleEntity> queryAll(int limit) {
        return aftersaleRepository.queryAll(Math.min(limit <= 0 ? DEFAULT_QUERY_LIMIT : limit, queryLimit));
    }

}
