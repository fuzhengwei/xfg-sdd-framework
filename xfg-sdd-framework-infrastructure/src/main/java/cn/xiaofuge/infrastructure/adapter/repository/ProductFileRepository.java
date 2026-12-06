package cn.xiaofuge.infrastructure.adapter.repository;

import cn.xiaofuge.domain.product.adapter.repository.IProductFileRepository;
import cn.xiaofuge.domain.product.model.entity.ProductFileEntity;
import cn.xiaofuge.infrastructure.dao.IProductFileDao;
import cn.xiaofuge.infrastructure.dao.IProductSkuDao;
import cn.xiaofuge.infrastructure.dao.po.ProductFilePO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 商品交付物文件仓储实现（product_file）
 */
@Slf4j
@Repository
public class ProductFileRepository implements IProductFileRepository {

    @Resource
    private IProductFileDao productFileDao;

    @Resource
    private IProductSkuDao productSkuDao;

    @Override
    public void save(ProductFileEntity file) {
        productFileDao.insert(ProductFilePO.builder()
                .fileNo(file.getFileNo())
                .originalName(file.getOriginalName())
                .storageName(file.getStorageName())
                .contentType(file.getContentType())
                .fileSize(file.getFileSize())
                .status(file.getStatus())
                .build());
    }

    @Override
    public ProductFileEntity queryByFileNo(String fileNo) {
        ProductFilePO po = productFileDao.queryByFileNo(fileNo);
        if (po == null) {
            return null;
        }
        return ProductFileEntity.builder()
                .id(po.getId())
                .fileNo(po.getFileNo())
                .originalName(po.getOriginalName())
                .storageName(po.getStorageName())
                .contentType(po.getContentType())
                .fileSize(po.getFileSize())
                .status(po.getStatus())
                .createTime(po.getCreateTime())
                .build();
    }

    @Override
    public List<ProductFileEntity> queryPage(int page, int size, String keyword) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return productFileDao.queryPage((safePage - 1) * safeSize, safeSize, kw).stream()
                .map(this::toEntity)
                .toList();
    }

    @Override
    public long count(String keyword) {
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return productFileDao.countAll(kw);
    }

    @Override
    public void updateStatus(String fileNo, String status) {
        productFileDao.updateStatus(fileNo, status);
    }

    @Override
    public void updateOriginalName(String fileNo, String originalName) {
        productFileDao.updateOriginalName(fileNo, originalName);
    }

    @Override
    public void deleteByFileNo(String fileNo) {
        productFileDao.deleteByFileNo(fileNo);
    }

    @Override
    public long countReference(String fileNo) {
        return productSkuDao.countByExtFileNo(fileNo);
    }

    private ProductFileEntity toEntity(ProductFilePO po) {
        if (po == null) {
            return null;
        }
        return ProductFileEntity.builder()
                .id(po.getId())
                .fileNo(po.getFileNo())
                .originalName(po.getOriginalName())
                .storageName(po.getStorageName())
                .contentType(po.getContentType())
                .fileSize(po.getFileSize())
                .status(po.getStatus())
                .createTime(po.getCreateTime())
                .build();
    }

}
