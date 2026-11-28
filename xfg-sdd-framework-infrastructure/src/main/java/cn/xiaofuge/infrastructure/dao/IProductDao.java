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

    ProductPO queryById(@Param("productId") Long productId);

    List<ProductPO> queryOnShelfPage(@Param("offset") int offset, @Param("size") int size);

    void insert(ProductPO productPO);

    void insertSku(ProductSkuPO skuPO);

}
