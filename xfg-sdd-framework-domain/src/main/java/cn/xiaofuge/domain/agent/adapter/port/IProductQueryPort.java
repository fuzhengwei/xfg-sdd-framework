package cn.xiaofuge.domain.agent.adapter.port;

import cn.xiaofuge.domain.agent.model.entity.ProductViewEntity;

import java.util.List;

/**
 * 商品查询 Port（agent 域客服工具 → product 域能力）
 * <p>
 * 领域间零依赖：跨域查询经本 port 收口，由 infrastructure/adapter/port 实现。
 * 商品信息为公开数据，不做用户归属过滤。
 */
public interface IProductQueryPort {

    /**
     * 按商品 ID 查详情（含 SKU 价格/库存/销量）；不存在返回 null
     */
    ProductViewEntity queryProductById(Long productId);

    /**
     * 上架商品分页（售卖侧）
     */
    List<ProductViewEntity> queryOnShelfPage(int page, int size);

}
