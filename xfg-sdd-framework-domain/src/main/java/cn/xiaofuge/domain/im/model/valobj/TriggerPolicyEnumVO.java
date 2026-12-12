package cn.xiaofuge.domain.im.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Agent 触发策略值对象（EnumVO 携带策略路由逻辑）
 * <p>
 * 触发判定归平台：命中后经 IImPushPort 向对应 Bot 连接下发 AGENT_TRIGGERED 事件，
 * 模型调用与执行全部留在 harness 侧。
 * <ul>
 *   <li>AT_MENTION：消息内容 @提及 Bot（内容含 @Bot名称 或 @BotId）</li>
 *   <li>MANUAL：仅人工触发（预留：平台侧手动触发接口）</li>
 *   <li>AUTO：每条人类消息自动触发（二期：合并窗口防抖后触发）</li>
 * </ul>
 */
@AllArgsConstructor
@Getter
public enum TriggerPolicyEnumVO {

    AT_MENTION("AT_MENTION"),
    MANUAL("MANUAL"),
    AUTO("AUTO");

    private final String code;

    /**
     * 判定一条消息是否命中本触发策略（botName / botId 由绑定关系给出）
     */
    public boolean matches(String content, String botName, String botId) {
        if (null == content || content.isBlank()) {
            return false;
        }
        return switch (this) {
            case AT_MENTION -> (null != botName && content.contains("@" + botName))
                    || (null != botId && content.contains("@" + botId));
            case MANUAL -> false;
            case AUTO -> true;
        };
    }

    public static TriggerPolicyEnumVO valueOfCode(String code) {
        for (TriggerPolicyEnumVO policy : values()) {
            if (policy.code.equalsIgnoreCase(code)) {
                return policy;
            }
        }
        // 默认 @提及，保证前向兼容
        return AT_MENTION;
    }

}
