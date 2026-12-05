package cn.xiaofuge.trigger.http;

import cn.xiaofuge.api.dto.ProductCreateRequestDTO;
import cn.xiaofuge.api.dto.ProductDetailResponseDTO;
import cn.xiaofuge.api.dto.ProductIntegrateRequestDTO;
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
                                    .fileNo(sku.getFileNo())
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
     * 通用商品创建/对接（按 sourceType 路由创建策略）——管理侧
     * <p>
     * 幂等：同源同 outNo 重复创建复用既有商品，不重复落库；
     * api_token 来源（卖 API 的服务包装为商品）需携带扩展信息与渠道坐标，
     * 支付成功后自动调外部接口创建售卖 Key 作为交付物。
     * <p>
     * 调试：{"sourceType":"api_token","outNo":"newapi-plan-2026","productName":"AI 助手 API 调用包",
     *        "extJson":"{\"expiredTime\":1798640098}",
     *        "skus":[{"skuName":"基础包·50万 quota","price":1990,"marketPrice":2990,"stock":100,
     *                 "extJson":"{\"remainQuota\":500000,\"unlimitedQuota\":false}"}],
     *        "channel":{"apiUrl":"http://180.76.188.127:3000/api/token/","appToken":"session 凭据"}}
     */
    @PostMapping("/integrate")
    public Response<Long> integrate(@RequestBody ProductIntegrateRequestDTO requestDTO) {
        try {
            log.info("商品对接. sourceType={} outNo={} productName={}",
                    requestDTO.getSourceType(), requestDTO.getOutNo(), requestDTO.getProductName());

            ProductCommandEntity command = ProductCommandEntity.builder()
                    .sourceType(requestDTO.getSourceType())
                    .outNo(requestDTO.getOutNo())
                    .productName(requestDTO.getProductName())
                    .description(requestDTO.getDescription())
                    .deliveryType(requestDTO.getDeliveryType())
                    .extJson(requestDTO.getExtJson())
                    .skus(requestDTO.getSkus() == null ? null : requestDTO.getSkus().stream()
                            .map(this::toIntegrateSkuItem)
                            .toList())
                    .channel(toChannelInfo(requestDTO.getChannel()))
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
     * 商品上下架流转——管理侧
     * <p>
     * 调试：POST /api/v1/product/shelf?productId=1&onShelf=false
     */
    @PostMapping("/shelf")
    public Response<Boolean> shelf(@RequestParam("productId") Long productId,
                                   @RequestParam("onShelf") boolean onShelf) {
        try {
            log.info("商品上下架. productId={} onShelf={}", productId, onShelf);
            productService.updateShelfStatus(productId, onShelf);
            return Response.<Boolean>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(true)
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

    private ProductCommandEntity.SkuItem toIntegrateSkuItem(ProductIntegrateRequestDTO.SkuItemDTO sku) {
        return ProductCommandEntity.SkuItem.builder()
                .skuName(sku.getSkuName())
                .price(sku.getPrice())
                .marketPrice(sku.getMarketPrice())
                .stock(sku.getStock())
                .extJson(sku.getExtJson())
                .build();
    }

    private ProductCommandEntity.ChannelInfo toChannelInfo(ProductIntegrateRequestDTO.ChannelDTO channel) {
        if (channel == null) {
            return null;
        }
        return ProductCommandEntity.ChannelInfo.builder()
                .channelName(channel.getChannelName())
                .apiUrl(channel.getApiUrl())
                .appId(channel.getAppId())
                .appToken(channel.getAppToken())
                .build();
    }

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
