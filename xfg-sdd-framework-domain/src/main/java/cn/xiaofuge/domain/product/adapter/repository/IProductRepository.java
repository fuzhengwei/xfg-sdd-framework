package cn.xiaofuge.domain.product.adapter.repository;

import cn.xiaofuge.domain.product.model.aggregate.ProductAggregate;
import cn.xiaofuge.domain.product.model.entity.ProductCommandEntity;
import cn.xiaofuge.domain.product.model.entity.SkuEntity;
import cn.xiaofuge.domain.product.model.valobj.ProductStatusEnumVO;

import java.util.List;

/**
 * 商品仓储接口（domain 定义，infrastructure 实现）
 */
public interface IProductRepository {

    /**
     * 创建商品（含 SKU 列表、对接信息与渠道配置），返回商品 ID
     * <p>
     * 幂等兜底：outNo 撞唯一索引 uk_source_out_no 时捕获冲突回查复用（并发双保险）
     */
    Long createProduct(ProductCommandEntity command);

    /**
     * 按来源与外部单号查商品（幂等检查，未对接返回 null）
     */
    ProductAggregate queryBySourceAndOutNo(String sourceType, String outNo);

    /**
     * 上下架流转（条件更新，商品不存在 affected=0）
     */
    void updateShelfStatus(Long productId, ProductStatusEnumVO targetStatus);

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
