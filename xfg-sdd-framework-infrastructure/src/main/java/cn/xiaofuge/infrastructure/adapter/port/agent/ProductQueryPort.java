package cn.xiaofuge.infrastructure.adapter.port.agent;

import cn.xiaofuge.domain.agent.adapter.port.IProductQueryPort;
import cn.xiaofuge.domain.agent.model.entity.ProductViewEntity;
import cn.xiaofuge.domain.product.adapter.repository.IProductRepository;
import cn.xiaofuge.domain.product.model.aggregate.ProductAggregate;
import cn.xiaofuge.domain.product.model.entity.SkuEntity;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 商品查询 Port 实现（agent 域客服工具 → product 域仓储）
 * <p>
 * 委托 product 域仓储接口查询并转换为 agent 域视图实体；商品为公开数据，不做用户归属过滤。
 */
@Component
public class ProductQueryPort implements IProductQueryPort {

    @Resource
    private IProductRepository productRepository;

    @Override
    public ProductViewEntity queryProductById(Long productId) {
        ProductAggregate product = productRepository.queryById(productId);
        return null == product ? null : toProductView(product);
    }

    @Override
    public List<ProductViewEntity> queryOnShelfPage(int page, int size) {
        // 客服视角查全渠道上架商品（销售范围是售卖面裁剪，不约束客服答疑）
        List<ProductAggregate> products = productRepository.queryOnShelfPage(page, size, null, null);
        if (null == products || products.isEmpty()) {
            return Collections.emptyList();
        }
        return products.stream().map(this::toProductView).collect(Collectors.toList());
    }

    /** 商品聚合 → 商品视图 */
    private ProductViewEntity toProductView(ProductAggregate product) {
        List<ProductViewEntity.Sku> skus = (null == product.getSkus() || product.getSkus().isEmpty())
                ? Collections.emptyList()
                : product.getSkus().stream()
                .map(this::toSkuView)
                .collect(Collectors.toList());
        return ProductViewEntity.builder()
                .productId(product.getId())
                .productName(product.getProductName())
                .description(product.getDescription())
                .deliveryType(product.getDeliveryType())
                .skus(skus)
                .build();
    }

    /** SKU 实体 → SKU 视图 */
    private ProductViewEntity.Sku toSkuView(SkuEntity sku) {
        return ProductViewEntity.Sku.builder()
                .skuId(sku.getId())
                .skuName(sku.getSkuName())
                .price(sku.getPrice())
                .marketPrice(sku.getMarketPrice())
                .stock(sku.getStock())
                .sales(sku.getSales())
                .build();
    }

}
