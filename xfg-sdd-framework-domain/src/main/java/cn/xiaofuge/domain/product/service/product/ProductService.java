package cn.xiaofuge.domain.product.service.product;

import cn.xiaofuge.domain.product.adapter.repository.IProductRepository;
import cn.xiaofuge.domain.product.model.aggregate.ProductAggregate;
import cn.xiaofuge.domain.product.model.entity.ProductCommandEntity;
import cn.xiaofuge.domain.product.model.entity.SkuEntity;
import cn.xiaofuge.domain.product.service.IProductService;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 商品领域服务实现
 * <p>
 * 上架/存在性断言收口在领域内（loadSaleableSku），
 * 库存两级扣减（Redis 预扣 + DB 权威）的编排由 case 层串联，本服务不感知调用方。
 */
@Slf4j
@Service
public class ProductService implements IProductService {

    @Resource
    private IProductRepository productRepository;

    @Override
    public Long createProduct(ProductCommandEntity command) {
        if (StringUtils.isBlank(command.getProductName()) || command.getSkus() == null || command.getSkus().isEmpty()) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "商品名或 SKU 列表为空");
        }
        for (ProductCommandEntity.SkuItem sku : command.getSkus()) {
            if (StringUtils.isBlank(sku.getSkuName()) || sku.getPrice() == null || sku.getPrice() <= 0) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "SKU 规格名或售价非法");
            }
            if (sku.getStock() == null || sku.getStock() < 0) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "SKU 库存非法");
            }
        }
        Long productId = productRepository.createProduct(command);
        log.info("商品创建完成. productId={} skuCount={}", productId, command.getSkus().size());
        return productId;
    }

    @Override
    public ProductAggregate queryProduct(Long productId) {
        if (productId == null) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "商品 ID 为空");
        }
        return productRepository.queryById(productId);
    }

    @Override
    public List<ProductAggregate> queryOnShelfPage(int page, int size) {
        return productRepository.queryOnShelfPage(Math.max(page, 1), Math.min(Math.max(size, 1), 50));
    }

    @Override
    public SkuEntity loadSaleableSku(Long skuId) {
        SkuEntity sku = productRepository.querySkuById(skuId);
        if (sku == null) {
            throw new AppException(ResponseCode.SKU_NOT_EXIST.getCode(), ResponseCode.SKU_NOT_EXIST.getInfo());
        }
        ProductAggregate product = productRepository.queryById(sku.getProductId());
        if (product == null) {
            throw new AppException(ResponseCode.PRODUCT_NOT_EXIST.getCode(), ResponseCode.PRODUCT_NOT_EXIST.getInfo());
        }
        // 上架断言收口在聚合根
        product.assertOnShelf();
        return sku;
    }

}
