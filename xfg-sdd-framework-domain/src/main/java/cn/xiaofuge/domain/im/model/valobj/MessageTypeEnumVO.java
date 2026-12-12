package cn.xiaofuge.domain.im.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * IM 消息类型值对象
 */
@AllArgsConstructor
@Getter
public enum MessageTypeEnumVO {

    TEXT("TEXT"),
    IMAGE("IMAGE"),
    FILE("FILE"),
    SYSTEM("SYSTEM");

    private final String code;

    public static MessageTypeEnumVO valueOfCode(String code) {
        for (MessageTypeEnumVO type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        // 兼容未知类型按文本处理，保证前向兼容
        return TEXT;
    }

}
