package cn.xiaofuge.domain.product.service.product;

import cn.xiaofuge.domain.product.adapter.repository.IProductRepository;
import cn.xiaofuge.domain.product.model.aggregate.ProductAggregate;
import cn.xiaofuge.domain.product.model.entity.ProductCommandEntity;
import cn.xiaofuge.domain.product.model.entity.SkuEntity;
import cn.xiaofuge.domain.product.model.valobj.ProductSourceEnumVO;
import cn.xiaofuge.domain.product.model.valobj.ProductStatusEnumVO;
import cn.xiaofuge.domain.product.service.IProductService;
import cn.xiaofuge.domain.product.service.product.strategy.IProductIntegrateStrategy;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 商品领域服务实现
 * <p>
 * 商品创建策略路由内聚在领域层：按策略 source() 组装路由表（参考 PaymentService
 * Map 注入路由模式），createProduct 依 command.sourceType（ProductSourceEnumVO）
 * 命中对应 IProductIntegrateStrategy 完成包装落库——接口不感知来源差异，
 * 新增商品来源 = 新增一个策略 Bean，零改动。
 * 上架/存在性断言收口在领域内（loadSaleableSku），库存两级扣减的编排由 case 层串联。
 */
@Slf4j
@Service
public class ProductService implements IProductService {

    private final IProductRepository productRepository;
    private final Map<ProductSourceEnumVO, IProductIntegrateStrategy> strategyMap;

    public ProductService(IProductRepository productRepository,
                          List<IProductIntegrateStrategy> integrateStrategies) {
        this.productRepository = productRepository;
        this.strategyMap = integrateStrategies.stream()
                .collect(Collectors.toMap(IProductIntegrateStrategy::source, Function.identity()));
        log.info("商品对接策略路由表装配完成. sources={}",
                strategyMap.keySet().stream().map(ProductSourceEnumVO::getCode).toList());
    }

    @Override
    public Long createProduct(ProductCommandEntity command) {
        // 来源未指定缺省本地库配置（与既有本地直建语义对齐）
        if (StringUtils.isBlank(command.getSourceType())) {
            command.setSourceType(ProductSourceEnumVO.LOCAL.getCode());
        }
        return integrate(command).getId();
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

    @Override
    public void updateShelfStatus(Long productId, boolean onShelf) {
        ProductAggregate product = productRepository.queryById(productId);
        if (product == null) {
            throw new AppException(ResponseCode.PRODUCT_NOT_EXIST.getCode(), ResponseCode.PRODUCT_NOT_EXIST.getInfo());
        }
        ProductStatusEnumVO target = onShelf ? ProductStatusEnumVO.ON_SHELF : ProductStatusEnumVO.OFF_SHELF;
        if (target == product.getStatus()) {
            log.info("商品状态无变化，幂等跳过. productId={} status={}", productId, target.getCode());
            return;
        }
        productRepository.updateShelfStatus(productId, target);
        log.info("商品上下架流转完成. productId={} status={}", productId, target.getCode());
    }

    /**
     * 对接路由：按来源命中策略并执行（幂等收口在策略模板）
     */
    private ProductAggregate integrate(ProductCommandEntity command) {
        ProductSourceEnumVO source = ProductSourceEnumVO.matches(command.getSourceType());
        if (source == null) {
            throw new AppException(ResponseCode.PRODUCT_SOURCE_NOT_SUPPORT.getCode(),
                    "不支持的商品对接来源: " + command.getSourceType());
        }
        IProductIntegrateStrategy strategy = strategyMap.get(source);
        if (strategy == null) {
            throw new AppException(ResponseCode.PRODUCT_SOURCE_NOT_SUPPORT.getCode(),
                    "商品对接策略未装配: " + source.getCode());
        }
        return strategy.integrate(command);
    }

}
