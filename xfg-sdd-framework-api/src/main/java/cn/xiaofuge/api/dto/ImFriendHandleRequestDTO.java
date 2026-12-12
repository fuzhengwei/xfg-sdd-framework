package cn.xiaofuge.api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * IM 好友申请处理请求 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImFriendHandleRequestDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 申请方用户ID */
    private String applicantUserId;

    /** true 同意 / false 拒绝 */
    private Boolean accept;

}
