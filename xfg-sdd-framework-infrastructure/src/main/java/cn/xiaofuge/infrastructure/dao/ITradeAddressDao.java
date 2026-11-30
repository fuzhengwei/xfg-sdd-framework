package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.TradeAddressPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 收货地址 DAO（trade_address）
 */
@Mapper
public interface ITradeAddressDao {

    TradeAddressPO queryByAddressNoAndUser(@Param("addressNo") String addressNo, @Param("userId") String userId);

    List<TradeAddressPO> queryByUserId(@Param("userId") String userId);

    int countByUserId(@Param("userId") String userId);

    int insert(TradeAddressPO po);

    int updateByAddressNoAndUser(TradeAddressPO po);

    int delete(@Param("addressNo") String addressNo, @Param("userId") String userId);

    /** 清除指定用户的其他默认地址（markDefault 互斥前置步骤） */
    int clearDefault(@Param("userId") String userId, @Param("excludeAddressNo") String excludeAddressNo);

}
