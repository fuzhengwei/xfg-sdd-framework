package cn.xiaofuge.domain.trade.service.logistics;

import cn.xiaofuge.domain.trade.adapter.port.IExpressTrackPort;
import cn.xiaofuge.domain.trade.adapter.repository.IOrderRepository;
import cn.xiaofuge.domain.trade.model.aggregate.OrderAggregate;
import cn.xiaofuge.domain.trade.model.entity.DeliveryRecordEntity;
import cn.xiaofuge.domain.trade.model.entity.ExpressTrackEntity;
import cn.xiaofuge.domain.trade.service.IExpressTrackService;
import cn.xiaofuge.domain.product.model.valobj.DeliveryTypeEnumVO;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 物流轨迹领域服务实现（内聚分包 service/logistics）
 * <p>
 * 编排：订单归属校验（防越权查他人轨迹）→ 发货记录取运单号（EXPRESS 交付）
 * → 渠道轨迹查询（Mock 模拟 / 快递鸟真实，经 IExpressTrackPort 防腐层）。
 */
@Slf4j
@Service
public class ExpressTrackService implements IExpressTrackService {

    /** 模拟运单的默认快递公司编码（顺丰） */
    private static final String DEFAULT_EXPRESS_CODE = "SF";

    @Resource
    private IOrderRepository orderRepository;

    @Resource
    private IExpressTrackPort expressTrackPort;

    @Override
    public List<ExpressTrackEntity> queryByOrderNo(String userId, String orderNo) {
        // 1. 订单归属校验（防越权查他人物流）
        OrderAggregate order = orderRepository.queryByOrderNoAndUser(orderNo, userId);
        if (order == null) {
            throw new AppException(ResponseCode.ORDER_NOT_EXIST.getCode(), ResponseCode.ORDER_NOT_EXIST.getInfo());
        }
        if (!DeliveryTypeEnumVO.EXPRESS.getCode().equals(order.getDeliveryType())) {
            // 虚拟交付无物流轨迹
            return List.of();
        }

        // 2. 发货记录取运单号（发货补偿异步，未发货返回空轨迹）
        List<DeliveryRecordEntity> records = orderRepository.queryDeliveryRecords(order.getId());
        if (records == null || records.isEmpty()) {
            log.info("物流轨迹查询：订单未发货. orderNo={}", orderNo);
            return List.of();
        }

        // 3. 渠道轨迹查询（取最近一条发货记录）
        DeliveryRecordEntity record = records.get(records.size() - 1);
        List<ExpressTrackEntity> tracks = expressTrackPort.queryTracks(DEFAULT_EXPRESS_CODE, record.getDeliveryContent());
        log.info("物流轨迹查询完成. orderNo={} waybillNo={} trackCount={}",
                orderNo, record.getDeliveryContent(), tracks.size());
        return tracks;
    }

}
