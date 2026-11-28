package cn.xiaofuge.domain.trade.adapter.port;

/**
 * 会员折扣查询防腐层端口（domain 定义，infrastructure 实现）
 * <p>
 * 会员身份体系尚未沉淀（未来 member 域），基础设施当前统一返回无折扣；
 * 届时仅替换 Port 实现，价格责任链零改动。
 */
public interface IMemberDiscountPort {

    /**
     * 查询用户折扣率（百分数，100 = 无折扣，95 = 95 折）
     */
    int discountRate(String userId);

}
