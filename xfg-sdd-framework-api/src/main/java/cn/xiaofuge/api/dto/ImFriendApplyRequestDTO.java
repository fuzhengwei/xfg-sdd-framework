package cn.xiaofuge.api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * IM 好友申请请求 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImFriendApplyRequestDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 目标用户ID */
    private String friendUserId;

    /** 申请备注 */
    private String applyNote;

}
