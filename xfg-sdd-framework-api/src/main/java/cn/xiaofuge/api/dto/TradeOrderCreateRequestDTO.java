package cn.xiaofuge.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 下单请求（P1 单 SKU）
 * <p>
 * 调试：{"skuId":1,"count":1}
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TradeOrderCreateRequestDTO {

    /** SKU ID */
    private Long skuId;

    /** 购买数量 */
    private Integer count;

    /** 备注（可空） */
    private String remark;

}
