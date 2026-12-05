package cn.xiaofuge.domain.trade.adapter.port;

import cn.xiaofuge.domain.trade.model.entity.RefundPolicyEntity;

/**
 * 商品退款策略查询端口（trade 域定义，infrastructure 适配 product 表）
 * <p>
 * 售后申请时按订单 SKU 关联商品读取退款策略；SKU 无归属商品或商品不存在返回 null
 * （调用方按默认策略「支持退款 + 7 天 + 自动」兜底或跳过校验）。
 */
public interface IProductRefundPolicyPort {

    /**
     * 按 SKU ID 查所属商品的退款策略；SKU/商品不存在返回 null
     */
    RefundPolicyEntity queryBySkuId(Long skuId);

    /**
     * 按商品 ID 查退款策略；商品不存在返回 null
     */
    RefundPolicyEntity queryByProductId(Long productId);

}
