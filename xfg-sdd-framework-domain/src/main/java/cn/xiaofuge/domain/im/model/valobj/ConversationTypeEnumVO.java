package cn.xiaofuge.domain.im.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * IM 会话类型值对象
 * <p>
 SINGLE 单聊（pairKey 去重）/ GROUP 群聊 / AGENT Agent 协作会话（发起人授权好友 + 绑定 Bot）
 */
@AllArgsConstructor
@Getter
public enum ConversationTypeEnumVO {

    SINGLE("SINGLE"),
    GROUP("GROUP"),
    AGENT("AGENT");

    private final String code;

    public static ConversationTypeEnumVO valueOfCode(String code) {
        for (ConversationTypeEnumVO type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("未知会话类型: " + code);
    }

}
