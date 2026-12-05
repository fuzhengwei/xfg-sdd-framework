package cn.xiaofuge.domain.product.service.product.file;

import cn.xiaofuge.domain.product.adapter.port.IFileStoragePort;
import cn.xiaofuge.domain.product.adapter.repository.IProductFileRepository;
import cn.xiaofuge.domain.product.model.entity.ProductFileEntity;
import cn.xiaofuge.domain.product.model.entity.ProductFileUploadCommandEntity;
import cn.xiaofuge.domain.product.service.IProductFileService;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * 商品交付物文件领域服务实现（EMAIL 文件商品资产，设计文档 §23）
 * <p>
 * 上传 = 存储端口落盘 + product_file 留痕（fileNo 唯一，建品侧经此引用交付物）；
 * 下载取档只查记录不碰介质（介质回读在 trigger 流式响应经 IFileStoragePort 完成）。
 */
@Slf4j
@Service
public class ProductFileService implements IProductFileService {

    /** 上传文件大小上限（字节，50MB） */
    private static final long MAX_FILE_SIZE = 50L * 1024 * 1024;

    @Resource
    private IFileStoragePort fileStoragePort;

    @Resource
    private IProductFileRepository productFileRepository;

    @Override
    public ProductFileEntity upload(ProductFileUploadCommandEntity command) {
        if (command == null || StringUtils.isBlank(command.getOriginalName()) || command.getStream() == null) {
            throw new AppException("0002", "上传文件名或内容为空");
        }
        if (command.getFileSize() != null && command.getFileSize() > MAX_FILE_SIZE) {
            throw new AppException("0002", "文件大小超出上限（50MB）");
        }

        // 文件业务号：F + 日期 + 随机段（建品引用幂等键，唯一索引兜底）
        String fileNo = "F" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        // 存储名：fileNo 保留原始扩展名（防路径穿越，磁盘名不回显）
        String extension = extractExtension(command.getOriginalName());
        String storageName = fileNo + extension;

        fileStoragePort.save(storageName, command.getStream());

        ProductFileEntity file = ProductFileEntity.builder()
                .fileNo(fileNo)
                .originalName(command.getOriginalName())
                .storageName(storageName)
                .contentType(command.getContentType())
                .fileSize(command.getFileSize())
                .status("ENABLE")
                .build();
        productFileRepository.save(file);
        log.info("交付物文件上传成功. fileNo={} originalName={} size={}",
                fileNo, command.getOriginalName(), command.getFileSize());
        return file;
    }

    @Override
    public ProductFileEntity queryByFileNo(String fileNo) {
        if (StringUtils.isBlank(fileNo)) {
            return null;
        }
        return productFileRepository.queryByFileNo(fileNo);
    }

    /**
     * 提取扩展名（保留下载回显体验，仅允许字母数字 1-10 位，防注入）
     */
    private String extractExtension(String originalName) {
        int idx = originalName.lastIndexOf('.');
        if (idx < 0 || idx == originalName.length() - 1) {
            return ".bin";
        }
        String ext = originalName.substring(idx);
        if (!ext.matches("\\.[a-zA-Z0-9]{1,10}")) {
            return ".bin";
        }
        return ext.toLowerCase();
    }

}
