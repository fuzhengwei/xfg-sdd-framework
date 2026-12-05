package cn.xiaofuge.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 商品持久化对象（product）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductPO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    private Long id;

    /** 商品名称 */
    private String productName;

    /** 商品描述 */
    private String description;

    /** 默认发货类型：virtual_code/virtual_rights/express */
    private String deliveryType;

    /** 状态：ON_SHELF/OFF_SHELF */
    private String status;

    /** 对接来源：local/api_token */
    private String sourceType;

    /** 销售平台渠道（一级渠道值，对接系统分配唯一值；default=未分配） */
    private String saleChannel;

    /** 外部商品唯一标识（幂等键，本地直建为 null） */
    private String outNo;

    /** 商品级扩展信息 JSON（对接策略自解释） */
    private String extJson;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;

}
