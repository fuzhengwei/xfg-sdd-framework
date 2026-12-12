package cn.xiaofuge.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * IM 好友关系持久化对象（im_friend）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImFriendPO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    private Long id;

    /** 申请方用户ID */
    private String userId;

    /** 接收方用户ID */
    private String friendId;

    /** 状态：PENDING/ACCEPTED/REJECTED/DELETED */
    private String status;

    /** 申请备注 */
    private String applyNote;

    /** 好友备注（存储方视角） */
    private String remark;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;

}
