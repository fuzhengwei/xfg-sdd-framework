package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.ProductSkuPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * SKU DAO
 */
@Mapper
public interface IProductSkuDao {

    ProductSkuPO queryById(@Param("skuId") Long skuId);

    List<ProductSkuPO> queryByProductId(@Param("productId") Long productId);

    /**
     * 权威扣减库存（条件更新防超卖）：affected = 1 成功，0 库存不足
     */
    int deductStock(@Param("skuId") Long skuId, @Param("count") int count);

    /**
     * 回补库存
     */
    int restoreStock(@Param("skuId") Long skuId, @Param("count") int count);

}
