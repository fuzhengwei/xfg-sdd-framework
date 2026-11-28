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

    /** 按订单查询发货记录 */
    List<TradeDeliveryPO> queryByOrderId(@Param("orderId") Long orderId);

    /** 新增发货记录 */
    void insert(TradeDeliveryPO deliveryPO);

}
