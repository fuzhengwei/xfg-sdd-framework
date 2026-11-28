package cn.xiaofuge.domain.auth.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 认证令牌实体（双令牌）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuthTokenEntity {

    /** 业务用户ID */
    private String userId;

    /** 访问令牌（JWT） */
    private String accessToken;

    /** 访问令牌过期时间 */
    private Date accessTokenExpire;

    /** 刷新令牌（不透明随机串） */
    private String refreshToken;

    /** 刷新令牌过期时间 */
    private Date refreshTokenExpire;

}
