package cn.xiaofuge.domain.im.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 好友关系状态值对象
 */
@AllArgsConstructor
@Getter
public enum FriendStatusEnumVO {

    PENDING("PENDING"),
    ACCEPTED("ACCEPTED"),
    REJECTED("REJECTED"),
    DELETED("DELETED");

    private final String code;

    public static FriendStatusEnumVO valueOfCode(String code) {
        for (FriendStatusEnumVO status : values()) {
            if (status.code.equalsIgnoreCase(code)) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知好友状态: " + code);
    }

}
