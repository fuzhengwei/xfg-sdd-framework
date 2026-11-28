package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.TradeOrderLogPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 订单流转日志 DAO
 */
@Mapper
public interface ITradeOrderLogDao {

    void insert(TradeOrderLogPO logPO);

}
