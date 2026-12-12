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
    SYSTEM("SYSTEM"),
    /** 消息表情回应：content 存表情字符，replyToSeq 指向目标消息，不产生独立气泡 */
    REACTION("REACTION"),
    /** 转发消息：content 为 JSON 包装 {from,fromType,msgType,content}，前端渲染来源标签 */
    FORWARDED("FORWARDED");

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
