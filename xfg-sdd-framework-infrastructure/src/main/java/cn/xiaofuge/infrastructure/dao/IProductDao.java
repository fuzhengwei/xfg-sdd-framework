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

    /** 分页查询上架商品（按创建时间倒序） */
    List<ProductPO> queryOnShelfPage(@Param("offset") int offset, @Param("size") int size);

    /** 新增商品 */
    void insert(ProductPO productPO);

    /** 新增 SKU */
    void insertSku(ProductSkuPO skuPO);

}
