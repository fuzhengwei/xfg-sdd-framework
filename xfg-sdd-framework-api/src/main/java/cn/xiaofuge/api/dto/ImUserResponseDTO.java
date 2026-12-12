package cn.xiaofuge.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * IM 用户搜索结果 DTO（加好友搜索）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImUserResponseDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户ID */
    private String userId;

    /** 用户名 */
    private String username;

    /** 昵称 */
    private String nickname;

    /** 头像地址（社交登录取平台头像，如 GitHub avatar_url；可空，前端 fallback 渐变首字） */
    private String avatar;

}
