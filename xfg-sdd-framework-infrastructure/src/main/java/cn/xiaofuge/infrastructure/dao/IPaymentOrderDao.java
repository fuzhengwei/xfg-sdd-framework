package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.PaymentOrderPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;

/**
 * 统一支付单 DAO
 */
@Mapper
public interface IPaymentOrderDao {

    PaymentOrderPO queryByMerchantOrderId(@Param("merchantOrderId") String merchantOrderId);

    void insert(PaymentOrderPO orderPO);

    int updatePrepayInfo(@Param("id") Long id,
                         @Param("channelCode") String channelCode,
                         @Param("prepayInfo") String prepayInfo);

    /**
     * 状态流转条件更新（乐观幂等）：仅当前状态为 WAITING 时生效
     */
    int updateStatusToSuccess(@Param("id") Long id,
                              @Param("channelTradeNo") String channelTradeNo,
                              @Param("payTime") Date payTime);

}
