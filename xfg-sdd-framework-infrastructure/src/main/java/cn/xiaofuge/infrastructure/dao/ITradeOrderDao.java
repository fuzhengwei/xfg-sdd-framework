package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.TradeOrderPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 交易订单 DAO
 */
@Mapper
public interface ITradeOrderDao {

    /** 按订单号查询 */
    TradeOrderPO queryByOrderNo(@Param("orderNo") String orderNo);

    /** 分页查询用户订单（按创建时间倒序） */
    List<TradeOrderPO> queryPageByUser(@Param("userId") String userId,
                                       @Param("offset") int offset, @Param("size") int size);

    /** 分页查询全量订单（管理侧，按创建时间倒序） */
    List<TradeOrderPO> queryPageAll(@Param("offset") int offset, @Param("size") int size);

    /**
     * 超时未支付订单（定时关单扫描）：CREATED 且 create_time 早于 now-timeoutMinutes（DB 端计算，规避时区转换）
     */
    List<TradeOrderPO> queryTimeoutUnpaidOrderList(@Param("timeoutMinutes") int timeoutMinutes,
                                                   @Param("size") int size);

    /**
     * 已支付未发货订单（发货补偿扫描）：PAID 且无生效发货记录
     */
    List<TradeOrderPO> queryPaidUnDeliveredOrderList(@Param("size") int size);

    /** 新增订单 */
    void insert(TradeOrderPO orderPO);

    /**
     * 状态流转条件更新（乐观幂等）：仅当前状态等于 expectStatus 时生效
     */
    int updateStatus(@Param("orderNo") String orderNo,
                     @Param("expectStatus") Integer expectStatus,
                     @Param("targetStatus") Integer targetStatus,
                     @Param("eventTime") Date eventTime);

    /**
     * 回写支付信息
     */
    int updatePayInfo(@Param("orderNo") String orderNo,
                      @Param("payChannelCode") String payChannelCode,
                      @Param("payMerchantOrderId") String payMerchantOrderId,
                      @Param("payTime") Date payTime);

}
