package cn.xiaofuge.domain.product.service;

import cn.xiaofuge.domain.product.model.aggregate.ProductAggregate;
import cn.xiaofuge.domain.product.model.entity.ProductCommandEntity;
import cn.xiaofuge.domain.product.model.entity.SkuEntity;

import java.util.List;

/**
 * 商品领域服务接口
 */
public interface IProductService {

    /**
     * 创建商品（含 SKU 定价与库存），返回商品 ID
     */
    Long createProduct(ProductCommandEntity command);

    /**
     * 商品详情（含 SKU 列表）
     */
    ProductAggregate queryProduct(Long productId);

    /**
     * 分页查询上架商品（售卖侧）
     */
    List<ProductAggregate> queryOnShelfPage(int page, int size);

    /**
     * 装载 SKU 并断言可售：商品存在且上架、SKU 存在
     * <p>
     * 断言失败抛 AppException（错误码 2001/2002/2003）
     */
    SkuEntity loadSaleableSku(Long skuId);

}
