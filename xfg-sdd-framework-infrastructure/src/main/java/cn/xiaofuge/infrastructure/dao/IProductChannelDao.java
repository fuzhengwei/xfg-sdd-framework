package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.ProductChannelPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * API 渠道商品配置 DAO
 */
@Mapper
public interface IProductChannelDao {

    ProductChannelPO queryBySkuId(@Param("skuId") Long skuId);

}
