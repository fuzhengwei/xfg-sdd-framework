package cn.xiaofuge.domain.im.model.entity;

import cn.xiaofuge.domain.im.model.valobj.FriendStatusEnumVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 好友关系实体（user_id 为申请方，friend_id 为接收方）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FriendEntity {

    /** 申请方用户ID */
    private String userId;

    /** 接收方用户ID */
    private String friendId;

    /** 关系状态 */
    private FriendStatusEnumVO status;

    /** 申请备注 */
    private String applyNote;

    /** 好友备注（存储方视角，user_id=设置人 时生效） */
    private String remark;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;

}
