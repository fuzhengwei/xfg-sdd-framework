package cn.xiaofuge.infrastructure.adapter.repository;

import cn.xiaofuge.domain.product.adapter.repository.IProductFileRepository;
import cn.xiaofuge.domain.product.model.entity.ProductFileEntity;
import cn.xiaofuge.infrastructure.dao.IProductFileDao;
import cn.xiaofuge.infrastructure.dao.po.ProductFilePO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/**
 * 商品交付物文件仓储实现（product_file）
 */
@Slf4j
@Repository
public class ProductFileRepository implements IProductFileRepository {

    @Resource
    private IProductFileDao productFileDao;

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
                .build();
    }

}
