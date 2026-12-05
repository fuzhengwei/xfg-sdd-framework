package cn.xiaofuge.domain.product.service;

import cn.xiaofuge.domain.product.model.entity.ProductFileEntity;
import cn.xiaofuge.domain.product.model.entity.ProductFileUploadCommandEntity;

/**
 * 商品交付物文件领域服务（管理侧上传 + 下载链路取档）
 */
public interface IProductFileService {

    /**
     * 上传交付物文件（管理后台）：存储介质落盘 + product_file 留痕
     *
     * @param command 上传命令（原始文件名/类型/大小/内容流）
     * @return 文件实体（fileNo 供 EMAIL 商品建品引用）
     */
    ProductFileEntity upload(ProductFileUploadCommandEntity command);

    /**
     * 按文件业务号查询（建品引用校验 / 下载链路取存储名）
     */
    ProductFileEntity queryByFileNo(String fileNo);

}
