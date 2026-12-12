package cn.xiaofuge.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * IM Bot 持久化对象（im_bot，token 存 SHA-256 摘要）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImBotPO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    private Long id;

    /** Bot 标识 */
    private String botId;

    /** 注册人用户ID */
    private String ownerUserId;

    /** Bot 名称 */
    private String name;

    /** 来源 harness 标注 */
    private String endpointDesc;

    /** Bot Token SHA-256 摘要（明文不落库） */
    private String tokenHash;

    /** 状态：ACTIVE/DISABLED */
    private String status;

    /** 创建时间 */
    private Date createTime;

}
