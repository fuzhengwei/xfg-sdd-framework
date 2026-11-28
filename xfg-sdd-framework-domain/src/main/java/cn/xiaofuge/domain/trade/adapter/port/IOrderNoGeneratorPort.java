package cn.xiaofuge.domain.trade.adapter.port;

/**
 * 订单号生成端口（domain 定义，infrastructure 实现——同 repository 适配 dao）
 * <p>
 * 全局唯一单号出口（幂等键，订单表唯一索引兜底）；
 * 由 infrastructure/adapter/port 基于 Redis 号段实现，多实例共享递增序列防撞号。
 */
public interface IOrderNoGeneratorPort {

    /**
     * 生成下一订单号（格式 T + yyyyMMdd + 6 位当日递增序号）
     */
    String nextOrderNo();

}
