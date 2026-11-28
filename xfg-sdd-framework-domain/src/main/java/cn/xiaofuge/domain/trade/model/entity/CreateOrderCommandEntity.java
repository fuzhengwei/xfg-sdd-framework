package cn.xiaofuge.domain.trade.model.entity;

import cn.xiaofuge.domain.trade.model.valobj.OrderAmountValObj;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 下单命令实体（case 层组装：跨域 SKU 快照由编排层搬运，trade 域不感知 product 域）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CreateOrderCommandEntity {

    /** 下单用户（登录域透传） */
    private String userId;

    /** SKU ID */
    private Long skuId;

    /** SKU 名称快照（CheckProductNode 装载） */
    private String skuName;

    /** 购买数量 */
    private Integer count;

    /** SKU 单价快照（单位：分，CheckProductNode 装载） */
    private Integer unitPrice;

    /** 发货类型快照（DeliveryTypeEnumVO.code，CheckProductNode 装载） */
    private String deliveryType;

    /** 金额三元组（CalculatePriceNode 价格链产出） */
    private OrderAmountValObj amount;

    /** 备注（可空） */
    private String remark;

}
