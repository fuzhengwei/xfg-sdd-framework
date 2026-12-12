package cn.xiaofuge.domain.im.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * IM 成员类型值对象
 * <p>
 * 通用成员模型的根基：人类（USER）与外部 Agent Harness 注册的机器人（BOT）
 * 在会话内一视同仁，消息信封只引用 sender 的 id 与 type。
 */
@AllArgsConstructor
@Getter
public enum MemberTypeEnumVO {

    USER("USER"),
    BOT("BOT");

    private final String code;

    public static MemberTypeEnumVO valueOfCode(String code) {
        for (MemberTypeEnumVO type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("未知成员类型: " + code);
    }

}
