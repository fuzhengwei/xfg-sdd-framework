package cn.xiaofuge.infrastructure.adapter.repository;

import cn.xiaofuge.domain.product.adapter.repository.IProductRepository;
import cn.xiaofuge.domain.product.model.aggregate.ProductAggregate;
import cn.xiaofuge.domain.product.model.entity.ProductCommandEntity;
import cn.xiaofuge.domain.product.model.entity.SkuEntity;
import cn.xiaofuge.domain.product.model.valobj.ProductSourceEnumVO;
import cn.xiaofuge.domain.product.model.valobj.ProductStatusEnumVO;
import cn.xiaofuge.infrastructure.dao.IProductChannelDao;
import cn.xiaofuge.infrastructure.dao.IProductDao;
import cn.xiaofuge.infrastructure.dao.IProductSkuDao;
import cn.xiaofuge.infrastructure.dao.po.ProductChannelPO;
import cn.xiaofuge.infrastructure.dao.po.ProductPO;
import cn.xiaofuge.infrastructure.dao.po.ProductSkuPO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 商品仓储实现（PO ↔ Entity 手写 builder 转换）
 * <p>
 * 对接幂等双保险之二（guard）：product 表唯一索引 uk_source_out_no 兜底并发撞号，
 * 冲突时回查复用既有商品 ID（与策略层 check 前置检查互补）；
 * API 型商品（含渠道坐标）在本仓储一次性落库 product + product_sku + product_channel，事务保证一致。
 */
@Slf4j
@Repository
public class ProductRepository implements IProductRepository {

    @Resource
    private IProductDao productDao;

    @Resource
    private IProductSkuDao productSkuDao;

    @Resource
    private IProductChannelDao productChannelDao;

    @Transactional(rollbackFor = Exception.class)
    @Override
    public Long createProduct(ProductCommandEntity command) {
        ProductPO productPO = ProductPO.builder()
                .productName(command.getProductName())
                .description(command.getDescription())
                .deliveryType(command.getDeliveryType())
                .status(ProductStatusEnumVO.ON_SHELF.getCode())
                .sourceType(StringUtils.isBlank(command.getSourceType())
                        ? ProductSourceEnumVO.LOCAL.getCode() : command.getSourceType())
                .saleChannel(StringUtils.isBlank(command.getSaleChannel())
                        ? "default" : command.getSaleChannel())
                .outNo(command.getOutNo())
                .extJson(command.getExtJson())
                .refundable(command.getRefundable() == null ? 1 : (command.getRefundable() ? 1 : 0))
                .refundDays(command.getRefundDays() == null ? 7 : command.getRefundDays())
                .refundMode(StringUtils.isBlank(command.getRefundMode()) ? "auto" : command.getRefundMode())
                .build();
        try {
            productDao.insert(productPO);
        } catch (DuplicateKeyException e) {
            // 并发撞唯一索引 uk_source_out_no：回查复用，保证幂等不重复创建
            ProductPO existing = productDao.queryBySourceAndOutNo(productPO.getSourceType(), productPO.getOutNo());
            if (existing != null) {
                log.info("商品并发对接撞号，回查复用. source={} outNo={} productId={}",
                        productPO.getSourceType(), productPO.getOutNo(), existing.getId());
                return existing.getId();
            }
            throw e;
        }

        for (ProductCommandEntity.SkuItem sku : command.getSkus()) {
            ProductSkuPO skuPO = ProductSkuPO.builder()
                    .productId(productPO.getId())
                    .skuName(sku.getSkuName())
                    .price(sku.getPrice())
                    .marketPrice(sku.getMarketPrice())
                    .stock(sku.getStock())
                    .sales(0)
                    .deliveryType(command.getDeliveryType())
                    .extJson(sku.getExtJson())
                    .build();
            productDao.insertSku(skuPO);

            // API 型商品：渠道坐标随 SKU 落库（发货侧按 skuId 路由外部系统调用）
            if (command.getChannel() != null) {
                productChannelDao.insert(toChannelPO(skuPO.getId(), command.getChannel()));
            }
        }
        return productPO.getId();
    }

    @Override
    public ProductAggregate queryBySourceAndOutNo(String sourceType, String outNo) {
        ProductPO productPO = productDao.queryBySourceAndOutNo(sourceType, outNo);
        return productPO == null ? null : toAggregate(productPO);
    }

    @Override
    public void updateShelfStatus(Long productId, ProductStatusEnumVO targetStatus) {
        int affected = productDao.updateShelfStatus(productId, targetStatus.getCode());
        if (affected == 0) {
            log.warn("商品上下架未生效（商品可能已删除）. productId={} target={}", productId, targetStatus.getCode());
        }
    }

    @Override
    public void updateRefundConfig(Long productId, Boolean refundable, Integer refundDays, String refundMode) {
        productDao.updateRefundConfig(productId,
                refundable == null ? 1 : (refundable ? 1 : 0),
                refundDays == null ? 7 : refundDays,
                StringUtils.isBlank(refundMode) ? "auto" : refundMode);
        log.info("商品退款策略配置. productId={} refundable={} refundDays={} refundMode={}", productId, refundable, refundDays, refundMode);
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
    public List<ProductAggregate> queryOnShelfPage(int page, int size, String saleChannel, List<String> deliveryTypes) {
        return productDao.queryOnShelfPage((page - 1) * size, size, saleChannel, deliveryTypes).stream()
                .map(this::toAggregate)
                .toList();
    }

    @Override
    public long queryOnShelfCount(String saleChannel, List<String> deliveryTypes) {
        return productDao.countOnShelf(saleChannel, deliveryTypes);
    }

    @Override
    public List<ProductAggregate> queryPageAll(int page, int size, String keyword, String beginTime, String endTime) {
        return productDao.queryPageAll((page - 1) * size, size, keyword == null || keyword.isBlank() ? null : keyword.trim(),
                        beginTime == null || beginTime.isBlank() ? null : beginTime.trim(),
                        endTime == null || endTime.isBlank() ? null : endTime.trim()).stream()
                .map(this::toAggregate)
                .toList();
    }

    @Override
    public long countAllProducts(String keyword, String beginTime, String endTime) {
        return productDao.countAllProducts(keyword == null || keyword.isBlank() ? null : keyword.trim(),
                beginTime == null || beginTime.isBlank() ? null : beginTime.trim(),
                endTime == null || endTime.isBlank() ? null : endTime.trim());
    }

    // ---------------- 内部转换 ----------------

    private ProductChannelPO toChannelPO(Long skuId, ProductCommandEntity.ChannelInfo channel) {
        return ProductChannelPO.builder()
                .skuId(skuId)
                .channelName(channel.getChannelName())
                .apiUrl(channel.getApiUrl())
                .appId(channel.getAppId())
                .appToken(channel.getAppToken())
                .extJson(channel.getExtJson())
                .status("ENABLE")
                .build();
    }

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
                .sourceType(productPO.getSourceType())
                .saleChannel(productPO.getSaleChannel())
                .outNo(productPO.getOutNo())
                .extJson(productPO.getExtJson())
                .refundable(productPO.getRefundable() == null || productPO.getRefundable() == 1)
                .refundDays(productPO.getRefundDays() == null ? 7 : productPO.getRefundDays())
                .refundMode(StringUtils.isBlank(productPO.getRefundMode()) ? "auto" : productPO.getRefundMode())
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
                .extJson(skuPO.getExtJson())
                .build();
    }

}
