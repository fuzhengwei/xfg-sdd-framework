package cn.xiaofuge.domain.product.adapter.repository;

import cn.xiaofuge.domain.product.model.entity.ProductFileEntity;

/**
 * 商品交付物文件仓储接口（product_file 表，domain 定义 infrastructure 实现）
 */
public interface IProductFileRepository {

    /** 保存文件记录（唯一索引 uk_file_no 幂等兜底） */
    void save(ProductFileEntity file);

    /** 按文件业务号查询（EMAIL 建品引用校验 / 下载链路取存储名） */
    ProductFileEntity queryByFileNo(String fileNo);

}
