package cn.xiaofuge.domain.auth.model.aggregate;

import cn.xiaofuge.domain.auth.model.valobj.UserStatusEnumVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用户聚合根（auth 域）
 * <p>
 * 聚合账号、凭据与状态；password 仅在域内参与凭据校验，
 * 对外输出一律转 UserEntity 安全视图（剥离密码），杜绝凭据泄露。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserAggregate {

    /** 自增主键 */
    private Long id;

    /** 业务用户ID（对外唯一标识） */
    private String userId;

    /** 登录名（唯一） */
    private String username;

    /** 登录密码（BCrypt 密文，仅域内可见） */
    private String password;

    /** 手机号（唯一，可空） */
    private String phone;

    /** 邮箱（唯一，可空；邮箱验证码注册/登录/绑定） */
    private String email;

    /** 昵称 */
    private String nickname;

    /** 头像地址（社交登录取平台头像，如 GitHub avatar_url；可空） */
    private String avatar;

    /** 个人简介（支持表情；可空） */
    private String bio;

    /** 社交平台 login 名（GitHub login，加好友可搜；可空） */
    private String platformLogin;

    /** 账号状态 */
    private UserStatusEnumVO status;

}
