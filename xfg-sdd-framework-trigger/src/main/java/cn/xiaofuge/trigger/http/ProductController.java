package cn.xiaofuge.trigger.http;

import cn.xiaofuge.api.dto.ProductCreateRequestDTO;
import cn.xiaofuge.api.dto.ProductDetailResponseDTO;
import cn.xiaofuge.api.response.Response;
import cn.xiaofuge.domain.product.model.aggregate.ProductAggregate;
import cn.xiaofuge.domain.product.model.entity.ProductCommandEntity;
import cn.xiaofuge.domain.product.model.entity.SkuEntity;
import cn.xiaofuge.domain.product.service.IProductService;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 商品入站适配器
 * <p>
 * 职责：DTO 校验与转换 → 直调商品域（轻量能力）→ 包装 Response；不做任何业务逻辑。
 */
@Slf4j
@RestController
@CrossOrigin
@RequestMapping("/api/v1/product")
public class ProductController {

    @Resource
    private IProductService productService;

    /**
     * 创建商品（含 SKU 定价与库存）——管理侧
     * <p>
     * 调试：{"productName":"星球年度会员","deliveryType":"virtual_code",
     *        "skus":[{"skuName":"标准版","price":9900,"marketPrice":19900,"stock":100}]}
     */
    @PostMapping("/create")
    public Response<Long> create(@RequestBody ProductCreateRequestDTO requestDTO) {
        try {
            log.info("创建商品. productName={}", requestDTO.getProductName());

            ProductCommandEntity command = ProductCommandEntity.builder()
                    .productName(requestDTO.getProductName())
                    .description(requestDTO.getDescription())
                    .deliveryType(requestDTO.getDeliveryType())
                    .skus(requestDTO.getSkus() == null ? null : requestDTO.getSkus().stream()
                            .map(sku -> ProductCommandEntity.SkuItem.builder()
                                    .skuName(sku.getSkuName())
                                    .price(sku.getPrice())
                                    .marketPrice(sku.getMarketPrice())
                                    .stock(sku.getStock())
                                    .build())
                            .toList())
                    .build();
            Long productId = productService.createProduct(command);

            return Response.<Long>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(productId)
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 商品详情（含 SKU 与定价）——售卖侧
     * <p>
     * 调试：GET /api/v1/product/detail?id=1
     */
    @GetMapping("/detail")
    public Response<ProductDetailResponseDTO> detail(@RequestParam("id") Long productId) {
        try {
            ProductAggregate product = productService.queryProduct(productId);
            if (product == null) {
                throw new AppException(ResponseCode.PRODUCT_NOT_EXIST.getCode(), ResponseCode.PRODUCT_NOT_EXIST.getInfo());
            }
            return Response.<ProductDetailResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(toDetail(product))
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 分页查询上架商品——售卖侧
     * <p>
     * 调试：GET /api/v1/product/page?page=1&size=10
     */
    @GetMapping("/page")
    public Response<List<ProductDetailResponseDTO>> page(@RequestParam(value = "page", defaultValue = "1") int page,
                                                         @RequestParam(value = "size", defaultValue = "10") int size) {
        try {
            List<ProductDetailResponseDTO> products = productService.queryOnShelfPage(page, size).stream()
                    .map(this::toDetail)
                    .toList();
            return Response.<List<ProductDetailResponseDTO>>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(products)
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    // ---------------- 内部支撑 ----------------

    private ProductDetailResponseDTO toDetail(ProductAggregate product) {
        return ProductDetailResponseDTO.builder()
                .productId(product.getId())
                .productName(product.getProductName())
                .description(product.getDescription())
                .deliveryType(product.getDeliveryType())
                .status(product.getStatus() == null ? null : product.getStatus().getCode())
                .skus(product.getSkus() == null ? null : product.getSkus().stream()
                        .map(this::toSkuItem)
                        .toList())
                .build();
    }

    private ProductDetailResponseDTO.SkuItemDTO toSkuItem(SkuEntity sku) {
        return ProductDetailResponseDTO.SkuItemDTO.builder()
                .skuId(sku.getId())
                .skuName(sku.getSkuName())
                .price(sku.getPrice())
                .marketPrice(sku.getMarketPrice())
                .stock(sku.getStock())
                .sales(sku.getSales())
                .build();
    }

    private <T> Response<T> buildErrorResponse(Exception e) {
        if (e instanceof AppException appException) {
            return Response.<T>builder()
                    .code(appException.getCode())
                    .info(appException.getInfo())
                    .build();
        }
        log.error("商品接口未知异常", e);
        return Response.<T>builder()
                .code(ResponseCode.UN_ERROR.getCode())
                .info(ResponseCode.UN_ERROR.getInfo())
                .build();
    }

}
