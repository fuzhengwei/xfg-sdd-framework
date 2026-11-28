package cn.xiaofuge.domain.trade.adapter.port;

/**
 * 兑换码码池防腐层端口（domain 定义，infrastructure 实现）
 * <p>
 * 码池实现（预导入兑换码表）对领域透明，出码失败由策略方转为 DELIVERY_FAIL。
 */
public interface ICodePoolPort {

    /**
     * 从码池取一枚未使用的兑换码并标记占用（原子）
     *
     * @return 兑换码；码池耗尽返回 null
     */
    String takeCode(Long orderId);

    /**
     * 归还兑换码（发货失败补偿：订单回退人工补发）
     */
    void giveBack(String code);

}
