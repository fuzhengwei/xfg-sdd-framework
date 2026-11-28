package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.TradeDeliveryPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 发货记录 DAO
 */
@Mapper
public interface ITradeDeliveryDao {

    List<TradeDeliveryPO> queryByOrderId(@Param("orderId") Long orderId);

    void insert(TradeDeliveryPO deliveryPO);

}
