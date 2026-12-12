package cn.xiaofuge.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * IM 会话持久化对象（im_conversation）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImConversationPO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 会话ID */
    private String conversationId;

    /** 类型：SINGLE/GROUP/AGENT */
    private String type;

    /** 会话名称 */
    private String name;

    /** 发起人用户ID */
    private String ownerId;

    /** 单聊去重键 min_max */
    private String pairKey;

    /** 创建时间 */
    private Date createTime;

}
