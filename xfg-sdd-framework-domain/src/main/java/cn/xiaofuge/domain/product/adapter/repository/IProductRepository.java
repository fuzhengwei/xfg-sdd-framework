package cn.xiaofuge.domain.product.adapter.repository;

import cn.xiaofuge.domain.product.model.aggregate.ProductAggregate;
import cn.xiaofuge.domain.product.model.entity.ProductCommandEntity;
import cn.xiaofuge.domain.product.model.entity.SkuEntity;

import java.util.List;

/**
 * 商品仓储接口（domain 定义，infrastructure 实现）
 */
public interface IProductRepository {

    /**
     * 创建商品（含 SKU 列表），返回商品 ID
     */
    Long createProduct(ProductCommandEntity command);

    /**
     * 按商品 ID 查聚合（含 SKU 列表）；不存在返回 null
     */
    ProductAggregate queryById(Long productId);

    /**
     * 按 SKU ID 查 SKU 实体；不存在返回 null
     */
    SkuEntity querySkuById(Long skuId);

    /**
     * 分页查询上架商品（售卖侧）
     */
    List<ProductAggregate> queryOnShelfPage(int page, int size);

}
