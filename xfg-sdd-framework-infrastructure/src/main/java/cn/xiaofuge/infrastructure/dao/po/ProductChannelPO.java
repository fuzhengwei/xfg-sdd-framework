package cn.xiaofuge.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * API 渠道商品配置 PO（product_channel 表）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductChannelPO {

    private Long id;

    private Long skuId;

    private String channelName;

    private String apiUrl;

    private String appId;

    private String appToken;

    private String extJson;

    private String status;

    private Date createTime;

    private Date updateTime;

}
