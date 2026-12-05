package cn.xiaofuge.trigger.http;

import cn.xiaofuge.api.response.Response;
import cn.xiaofuge.domain.product.model.entity.ProductFileEntity;
import cn.xiaofuge.domain.product.model.entity.ProductFileUploadCommandEntity;
import cn.xiaofuge.domain.product.service.IProductFileService;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 商品交付物文件入站适配器（管理侧，§23）
 * <p>
 * 职责：multipart 参数校验 → 直调商品域文件服务（轻量单域能力）→ 包装 Response。
 * 上传需登录态（不在白名单）；EMAIL 商品建品经 fileNo 引用交付物。
 */
@Slf4j
@RestController
@CrossOrigin
@RequestMapping("/api/v1/product/file")
public class ProductFileController {

    @Resource
    private IProductFileService productFileService;

    /**
     * 上传交付物文件（管理后台，EMAIL 文件商品建品前置步骤）
     * <p>
     * 调试：curl -F "file=@demo.pdf" -H "Authorization: Bearer $TOKEN" .../api/v1/product/file/upload
     */
    @PostMapping("/upload")
    public Response<ProductFileEntity> upload(@RequestParam("file") MultipartFile file) {
        try {
            if (file == null || file.isEmpty()) {
                throw new AppException("0002", "上传文件为空");
            }
            log.info("交付物文件上传. originalName={} size={}", file.getOriginalFilename(), file.getSize());

            ProductFileEntity entity = productFileService.upload(ProductFileUploadCommandEntity.builder()
                    .originalName(file.getOriginalFilename())
                    .contentType(file.getContentType())
                    .fileSize(file.getSize())
                    .stream(file.getInputStream())
                    .build());

            return Response.<ProductFileEntity>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(entity)
                    .build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    private <T> Response<T> buildErrorResponse(Exception e) {
        if (e instanceof AppException appException) {
            return Response.<T>builder()
                    .code(appException.getCode())
                    .info(appException.getInfo())
                    .build();
        }
        log.error("文件上传未知异常", e);
        return Response.<T>builder()
                .code(ResponseCode.UN_ERROR.getCode())
                .info(ResponseCode.UN_ERROR.getInfo())
                .build();
    }

}
