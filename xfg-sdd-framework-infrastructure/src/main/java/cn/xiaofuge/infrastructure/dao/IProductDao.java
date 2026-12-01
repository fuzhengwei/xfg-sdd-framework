package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.ProductPO;
import cn.xiaofuge.infrastructure.dao.po.ProductSkuPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 商品 DAO
 */
@Mapper
public interface IProductDao {

    /** 按商品ID查询 */
    ProductPO queryById(@Param("productId") Long productId);

    /** 按来源与外部单号查询（对接幂等检查） */
    ProductPO queryBySourceAndOutNo(@Param("sourceType") String sourceType, @Param("outNo") String outNo);

    /** 分页查询上架商品（按创建时间倒序） */
    List<ProductPO> queryOnShelfPage(@Param("offset") int offset, @Param("size") int size);

    /** 新增商品 */
    void insert(ProductPO productPO);

    /** 新增 SKU */
    void insertSku(ProductSkuPO skuPO);

    /** 上下架状态流转 */
    int updateShelfStatus(@Param("productId") Long productId, @Param("status") String status);

}
