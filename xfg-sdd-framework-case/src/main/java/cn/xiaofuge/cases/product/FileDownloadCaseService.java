package cn.xiaofuge.cases.product;

import cn.xiaofuge.cases.IFileDownloadCaseService;
import cn.xiaofuge.domain.product.adapter.port.IFileDownloadTokenPort;
import cn.xiaofuge.domain.product.adapter.port.IFileStoragePort;
import cn.xiaofuge.domain.product.model.entity.FileDownloadResultEntity;
import cn.xiaofuge.domain.product.model.entity.FileTokenEntity;
import cn.xiaofuge.domain.product.model.entity.ProductFileEntity;
import cn.xiaofuge.domain.product.service.IProductFileService;
import cn.xiaofuge.domain.trade.model.aggregate.OrderAggregate;
import cn.xiaofuge.domain.trade.model.valobj.OrderStatusEnumVO;
import cn.xiaofuge.domain.trade.service.IOrderService;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 交付文件下载用例编排（跨域：product 文件资产 × trade 订单状态，§23）
 * <p>
 * 校验链：令牌解析（无效/过期 → 2119）→ 订单已交付（未支付/已退款不可下载 → 2119）
 * → 文件记录取档（不存在/禁用 → 2119）→ 存储介质回读。
 * 下载端点白名单免登录，令牌即唯一凭证——随机不可枚举 + 订单状态二次校验兜底。
 */
@Slf4j
@Service
public class FileDownloadCaseService implements IFileDownloadCaseService {

    @Resource
    private IFileDownloadTokenPort fileDownloadTokenPort;

    @Resource
    private IProductFileService productFileService;

    @Resource
    private IFileStoragePort fileStoragePort;

    @Resource
    private IOrderService orderService;

    @Override
    public FileDownloadResultEntity download(String token) {
        // 1. 令牌解析（随机令牌，无效/过期 → 2119）
        FileTokenEntity tokenPayload = fileDownloadTokenPort.resolveToken(token);
        if (tokenPayload == null) {
            log.warn("下载令牌无效或已过期. token={}", token);
            throw new AppException(ResponseCode.DOWNLOAD_TOKEN_INVALID.getCode(),
                    ResponseCode.DOWNLOAD_TOKEN_INVALID.getInfo());
        }

        // 2. 订单状态校验：仅 DELIVERED/COMPLETED 可下载（退款/未支付订单取不到文件）
        OrderAggregate order = orderService.queryByOrderNo(tokenPayload.getOrderNo());
        if (order == null || (order.getStatus() != OrderStatusEnumVO.DELIVERED
                && order.getStatus() != OrderStatusEnumVO.COMPLETED)) {
            log.warn("下载令牌对应订单状态不可下载. orderNo={} status={}",
                    tokenPayload.getOrderNo(), order == null ? "不存在" : order.getStatus());
            throw new AppException(ResponseCode.DOWNLOAD_TOKEN_INVALID.getCode(),
                    ResponseCode.DOWNLOAD_TOKEN_INVALID.getInfo());
        }

        // 3. 文件记录取档 + 介质回读
        ProductFileEntity file = productFileService.queryByFileNo(tokenPayload.getFileNo());
        if (file == null || !"ENABLE".equals(file.getStatus())) {
            log.warn("下载令牌对应文件不可用. fileNo={}", tokenPayload.getFileNo());
            throw new AppException(ResponseCode.DOWNLOAD_TOKEN_INVALID.getCode(),
                    ResponseCode.DOWNLOAD_TOKEN_INVALID.getInfo());
        }
        java.io.File storageFile = fileStoragePort.read(file.getStorageName());
        if (storageFile == null) {
            log.error("交付物文件存储缺失. fileNo={} storageName={}", file.getFileNo(), file.getStorageName());
            throw new AppException(ResponseCode.DOWNLOAD_TOKEN_INVALID.getCode(),
                    ResponseCode.DOWNLOAD_TOKEN_INVALID.getInfo());
        }

        log.info("交付文件下载校验通过. orderNo={} fileNo={} originalName={}",
                order.getOrderNo(), file.getFileNo(), file.getOriginalName());
        return FileDownloadResultEntity.builder()
                .orderNo(order.getOrderNo())
                .fileNo(file.getFileNo())
                .originalName(file.getOriginalName())
                .contentType(file.getContentType())
                .fileSize(file.getFileSize())
                .storageFile(storageFile)
                .build();
    }

}
