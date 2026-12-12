package cn.xiaofuge.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 用户持久化对象（user）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserPO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    private Long id;

    /** 业务用户ID（对外唯一标识） */
    private String userId;

    /** 登录名（唯一） */
    private String username;

    /** 登录密码（BCrypt 密文） */
    private String password;

    /** 手机号（唯一，可空） */
    private String phone;

    /** 邮箱（唯一，可空；邮箱验证码注册/登录/绑定） */
    private String email;

    /** 昵称 */
    private String nickname;

    /** 头像地址（社交登录取平台头像；可空） */
    private String avatar;

    /** 个人简介（支持表情；可空） */
    private String bio;

    /** 社交平台 login 名（GitHub login，加好友可搜；可空） */
    private String platformLogin;

    /** 状态：NORMAL/DISABLED/LOCKED */
    private String status;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;

}
