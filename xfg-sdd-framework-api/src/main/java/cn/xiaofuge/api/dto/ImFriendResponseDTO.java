package cn.xiaofuge.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * IM 好友关系 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImFriendResponseDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 好友用户ID（统一返回"对方"） */
    private String friendUserId;

    /** 好友用户名 */
    private String friendUsername;

    /** 好友昵称 */
    private String friendNickname;

    /** 好友头像地址（社交登录取平台头像；可空） */
    private String friendAvatar;

    /** 关系状态 */
    private String status;

    /** 申请备注 */
    private String applyNote;

    /** 好友备注（好友列表返回；设置方视角） */
    private String friendRemark;

}
