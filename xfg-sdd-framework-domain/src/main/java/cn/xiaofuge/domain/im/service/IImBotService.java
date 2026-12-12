package cn.xiaofuge.domain.im.service;

import cn.xiaofuge.domain.im.model.entity.AgentBindingEntity;
import cn.xiaofuge.domain.im.model.entity.BotRegisterResultEntity;
import cn.xiaofuge.domain.im.model.entity.BotTriggerEventEntity;
import cn.xiaofuge.domain.im.model.entity.MessageEntity;
import cn.xiaofuge.domain.im.model.valobj.TriggerPolicyEnumVO;

import java.util.List;

/**
 * IM Bot / Agent 绑定领域服务接口
 */
public interface IImBotService {

    /**
     * 注册 Bot（生成 botId 与 Bot Token；Token 明文仅本次返回）
     */
    BotRegisterResultEntity register(String ownerUserId, String name, String endpointDesc);

    /**
     * 绑定 Bot 到会话（需会话 OWNER/ADMIN）
     */
    void bind(String conversationId, String botId, TriggerPolicyEnumVO policy, String operatorUserId);

    /**
     * 会话绑定的全部 Agent
     */
    List<AgentBindingEntity> bindingsOfConversation(String conversationId);

    /**
     * Bot 被绑定到的全部会话（X-Bot-Token 自查订阅面 / 断线重连恢复订阅用）
     */
    List<AgentBindingEntity> bindingsOfBot(String botId);

    /**
     * 消息到达后的触发判定：按绑定策略命中即持久化触发事件并尽力 WS 下发
     * AGENT_TRIGGERED（AUTO 策略二期实现合并窗口，当前等价于即时触发）。
     * 仅人类消息参与判定（BOT 发送的消息一律跳过，防回声死循环）。
     */
    void triggerOnMessage(MessageEntity message);

    /**
     * 按 id 游标增量拉取 Bot 触发事件（X-Bot-Token 补拉通道；WS 断线期间的触发由此兜底）
     *
     * @param botId  Bot 标识
     * @param fromId 已处理的最大事件 id（首次传 0）
     * @param limit  单次上限（服务端封顶）
     */
    List<BotTriggerEventEntity> triggersOfBot(String botId, long fromId, int limit);

    /**
     * Bot 是否在线
     */
    boolean isOnline(String botId);

}
