package cn.xiaofuge.infrastructure.adapter.repository;

import cn.xiaofuge.domain.product.adapter.repository.IProductRepository;
import cn.xiaofuge.domain.product.model.aggregate.ProductAggregate;
import cn.xiaofuge.domain.product.model.entity.ProductCommandEntity;
import cn.xiaofuge.domain.product.model.entity.SkuEntity;
import cn.xiaofuge.domain.product.model.valobj.ProductStatusEnumVO;
import cn.xiaofuge.infrastructure.dao.IProductDao;
import cn.xiaofuge.infrastructure.dao.po.ProductPO;
import cn.xiaofuge.infrastructure.dao.po.ProductSkuPO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 商品仓储实现（PO ↔ Entity 手写 builder 转换）
 */
@Slf4j
@Repository
public class ProductRepository implements IProductRepository {

    @Resource
    private IProductDao productDao;

    @Resource
    private cn.xiaofuge.infrastructure.dao.IProductSkuDao productSkuDao;

    @Override
    public Long createProduct(ProductCommandEntity command) {
        ProductPO productPO = ProductPO.builder()
                .productName(command.getProductName())
                .description(command.getDescription())
                .deliveryType(command.getDeliveryType())
                .status(ProductStatusEnumVO.ON_SHELF.getCode())
                .build();
        productDao.insert(productPO);

        for (ProductCommandEntity.SkuItem sku : command.getSkus()) {
            productDao.insertSku(ProductSkuPO.builder()
                    .productId(productPO.getId())
                    .skuName(sku.getSkuName())
                    .price(sku.getPrice())
                    .marketPrice(sku.getMarketPrice())
                    .stock(sku.getStock())
                    .sales(0)
                    .deliveryType(command.getDeliveryType())
                    .build());
        }
        return productPO.getId();
    }

    @Override
    public ProductAggregate queryById(Long productId) {
        ProductPO productPO = productDao.queryById(productId);
        if (productPO == null) {
            return null;
        }
        return toAggregate(productPO);
    }

    @Override
    public SkuEntity querySkuById(Long skuId) {
        return toSkuEntity(productSkuDao.queryById(skuId));
    }

    @Override
    public List<ProductAggregate> queryOnShelfPage(int page, int size) {
        return productDao.queryOnShelfPage((page - 1) * size, size).stream()
                .map(this::toAggregate)
                .toList();
    }

    // ---------------- 内部转换 ----------------

    private ProductAggregate toAggregate(ProductPO productPO) {
        List<SkuEntity> skus = productSkuDao.queryByProductId(productPO.getId()).stream()
                .map(this::toSkuEntity)
                .toList();
        return ProductAggregate.builder()
                .id(productPO.getId())
                .productName(productPO.getProductName())
                .description(productPO.getDescription())
                .deliveryType(productPO.getDeliveryType())
                .status(ProductStatusEnumVO.valueOfCode(productPO.getStatus()))
                .skus(skus)
                .build();
    }

    private SkuEntity toSkuEntity(ProductSkuPO skuPO) {
        if (skuPO == null) {
            return null;
        }
        return SkuEntity.builder()
                .id(skuPO.getId())
                .productId(skuPO.getProductId())
                .skuName(skuPO.getSkuName())
                .price(skuPO.getPrice())
                .marketPrice(skuPO.getMarketPrice())
                .stock(skuPO.getStock())
                .sales(skuPO.getSales())
                .deliveryType(skuPO.getDeliveryType())
                .build();
    }

}
