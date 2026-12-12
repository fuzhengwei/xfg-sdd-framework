package cn.xiaofuge.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * IM 设置好友备注请求 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImFriendRemarkRequestDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 好友用户ID */
    private String friendUserId;

    /** 备注内容（≤32 字，空串表示清除） */
    private String remark;

}
