package cn.xiaofuge.ai.domain.agent.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 模型协议类型枚举值对象
 */
@Getter
@AllArgsConstructor
public enum ProtocolTypeEnumVO {

    OPENAI("openai", "OpenAI 兼容协议"),
    ;

    private final String code;
    private final String desc;

    public static ProtocolTypeEnumVO fromCode(String code) {
        for (ProtocolTypeEnumVO protocol : values()) {
            if (protocol.getCode().equals(code)) {
                return protocol;
            }
        }
        throw new IllegalArgumentException("不支持的模型协议: " + code);
    }

}
