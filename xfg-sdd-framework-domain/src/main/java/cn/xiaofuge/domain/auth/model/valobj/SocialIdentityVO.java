package cn.xiaofuge.domain.auth.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 社交授权身份值对象（授权码换取结果的全量信息）
 * <p>
 * openId 为必有能力；avatar/nickname/username 由平台返回能力决定
 * （GitHub/微信等 OAuth 用户资料接口提供，Mock 平台为 null）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SocialIdentityVO {

    /** 平台内唯一标识（GitHub uuid / 微信 openId） */
    private String openId;

    /** 平台头像地址（GitHub avatar_url 等；平台不提供时为 null） */
    private String avatar;

    /** 平台昵称/登录名（GitHub login 等；平台不提供时为 null） */
    private String nickname;

    /** 平台展示用户名（与 nickname 相同时前端自行取用） */
    private String username;

}
