package cn.xiaofuge.domain.im.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 会话成员角色值对象（人与 Bot 一视同仁）
 */
@AllArgsConstructor
@Getter
public enum MemberRoleEnumVO {

    OWNER("OWNER"),
    ADMIN("ADMIN"),
    MEMBER("MEMBER");

    private final String code;

    /**
     * 是否拥有会话管理权（邀请成员、绑定 Bot）
     */
    public boolean canManage() {
        return this == OWNER || this == ADMIN;
    }

    public static MemberRoleEnumVO valueOfCode(String code) {
        for (MemberRoleEnumVO role : values()) {
            if (role.code.equalsIgnoreCase(code)) {
                return role;
            }
        }
        return MEMBER;
    }

}
