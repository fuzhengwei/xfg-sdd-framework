package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.ProductFilePO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 商品交付物文件 DAO（product_file）
 */
@Mapper
public interface IProductFileDao {

    /** 按文件业务号查询 */
    ProductFilePO queryByFileNo(@Param("fileNo") String fileNo);

    /** 新增文件记录 */
    void insert(ProductFilePO filePO);

}
