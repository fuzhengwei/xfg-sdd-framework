package cn.xiaofuge.infrastructure.adapter.repository;

import cn.xiaofuge.domain.trade.adapter.repository.IAftersaleRepository;
import cn.xiaofuge.domain.trade.model.entity.AftersaleEntity;
import cn.xiaofuge.domain.trade.model.valobj.AftersaleStatusEnumVO;
import cn.xiaofuge.infrastructure.dao.ITradeAftersaleDao;
import cn.xiaofuge.infrastructure.dao.po.TradeAftersalePO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 售后单仓储实现（适配 trade_aftersale 表；PO ↔ Entity 转换）
 */
@Slf4j
@Component
public class TradeAftersaleRepository implements IAftersaleRepository {

    @Resource
    private ITradeAftersaleDao tradeAftersaleDao;

    @Override
    public AftersaleEntity save(AftersaleEntity aftersale) {
        TradeAftersalePO po = TradeAftersalePO.builder()
                .afterSaleNo(aftersale.getAfterSaleNo())
                .orderNo(aftersale.getOrderNo())
                .userId(aftersale.getUserId())
                .refundAmount(aftersale.getRefundAmount())
                .reason(aftersale.getReason())
                .status(aftersale.getStatus().getCode())
                .build();
        tradeAftersaleDao.insert(po);
        aftersale.setId(po.getId());
        return aftersale;
    }

    @Override
    public AftersaleEntity queryByAfterSaleNo(String afterSaleNo) {
        return toEntity(tradeAftersaleDao.queryByAfterSaleNo(afterSaleNo));
    }

    @Override
    public AftersaleEntity queryApplyingByOrderNo(String orderNo) {
        return toEntity(tradeAftersaleDao.queryApplyingByOrderNo(orderNo));
    }

    @Override
    public List<AftersaleEntity> queryByUserId(String userId, int limit) {
        return tradeAftersaleDao.queryByUserId(userId, limit).stream().map(this::toEntity).toList();
    }

    @Override
    public List<AftersaleEntity> queryPageAll(int page, int size, String keyword, Integer status, String beginTime, String endTime) {
        return tradeAftersaleDao.queryPageAll((Math.max(page, 1) - 1) * Math.max(size, 1), Math.max(size, 1),
                        keyword == null || keyword.isBlank() ? null : keyword.trim(), status,
                        beginTime == null || beginTime.isBlank() ? null : beginTime.trim(),
                        endTime == null || endTime.isBlank() ? null : endTime.trim())
                .stream().map(this::toEntity).toList();
    }

    @Override
    public long countPageAll(String keyword, Integer status, String beginTime, String endTime) {
        return tradeAftersaleDao.countPageAll(keyword == null || keyword.isBlank() ? null : keyword.trim(), status,
                beginTime == null || beginTime.isBlank() ? null : beginTime.trim(),
                endTime == null || endTime.isBlank() ? null : endTime.trim());
    }

    @Override
    public void markSuccess(String afterSaleNo, String refundNo) {
        tradeAftersaleDao.markSuccess(afterSaleNo, refundNo);
    }

    @Override
    public void markProcessing(String afterSaleNo, String refundNo) {
        tradeAftersaleDao.markProcessing(afterSaleNo, refundNo);
    }

    @Override
    public void markFailed(String afterSaleNo, String failReason) {
        tradeAftersaleDao.markFailed(afterSaleNo, failReason);
    }

    @Override
    public int markReject(String afterSaleNo, String failReason) {
        return tradeAftersaleDao.markReject(afterSaleNo, failReason);
    }

    private AftersaleEntity toEntity(TradeAftersalePO po) {
        if (po == null) {
            return null;
        }
        return AftersaleEntity.builder()
                .id(po.getId())
                .afterSaleNo(po.getAfterSaleNo())
                .orderNo(po.getOrderNo())
                .userId(po.getUserId())
                .refundAmount(po.getRefundAmount())
                .reason(po.getReason())
                .status(AftersaleStatusEnumVO.valueOfCode(po.getStatus()))
                .refundNo(po.getRefundNo())
                .failReason(po.getFailReason())
                .refundTime(po.getRefundTime())
                .build();
    }

}
