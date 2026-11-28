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

    /** 昵称 */
    private String nickname;

    /** 账号状态 */
    private UserStatusEnumVO status;

}
