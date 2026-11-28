package cn.xiaofuge.domain.auth.model.entity;

import cn.xiaofuge.domain.auth.model.valobj.UserStatusEnumVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用户实体（安全视图）
 * <p>
 * 对外输出的用户信息，不含任何凭据字段。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserEntity {

    /** 业务用户ID */
    private String userId;

    /** 登录名 */
    private String username;

    /** 昵称 */
    private String nickname;

    /** 手机号 */
    private String phone;

    /** 账号状态 */
    private UserStatusEnumVO status;

}
