package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.TradeOrderItemPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 订单子单 DAO
 */
@Mapper
public interface ITradeOrderItemDao {

    List<TradeOrderItemPO> queryByOrderId(@Param("orderId") Long orderId);

    void insert(TradeOrderItemPO itemPO);

}
