package cn.xiaofuge.domain.product.service;

import cn.xiaofuge.domain.product.model.aggregate.ProductAggregate;
import cn.xiaofuge.domain.product.model.entity.ProductCommandEntity;
import cn.xiaofuge.domain.product.model.entity.SkuEntity;

import java.util.List;

/**
 * 商品领域服务接口（商品库能力，交易过程的售卖侧视图）
 * <p>
 * 面向交易过程的标准商品能力：创建 → 售卖查询 → 上下架 → 可售断言。
 * 商品的来源差异（本地直建/外部系统包装）不在此暴露：创建时按
 * command.sourceType（ProductSourceEnumVO）路由对应策略，由实现类收口。
 */
public interface IProductService {

    /**
     * 创建商品（含 SKU 定价与库存），返回商品 ID
     * <p>
     * 按 command.sourceType（ProductSourceEnumVO）路由对应创建策略，
     * 未指定缺省 local；幂等由策略收口（同源同外部单号复用既有商品）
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

    /**
     * 上下架流转：商品售卖开关（下架商品立即退出可售断言）
     */
    void updateShelfStatus(Long productId, boolean onShelf);

}
