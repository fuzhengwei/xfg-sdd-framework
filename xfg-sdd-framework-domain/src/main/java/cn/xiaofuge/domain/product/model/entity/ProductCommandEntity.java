package cn.xiaofuge.domain.product.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 商品创建命令实体（管理侧）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductCommandEntity {

    /** 商品名称 */
    private String productName;

    /** 商品描述 */
    private String description;

    /** 默认发货类型（DeliveryTypeEnumVO.code） */
    private String deliveryType;

    /** SKU 列表（定价与库存） */
    private List<SkuItem> skus;

    /**
     * SKU 明细
     */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class SkuItem {

        /** 规格名称 */
        private String skuName;

        /** 售价（单位：分） */
        private Integer price;

        /** 市场价（单位：分，可空） */
        private Integer marketPrice;

        /** 初始库存 */
        private Integer stock;

    }

}
