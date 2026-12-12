package cn.xiaofuge.domain.im.adapter.repository;

import cn.xiaofuge.domain.im.model.entity.AgentBindingEntity;
import cn.xiaofuge.domain.im.model.entity.BotEntity;
import cn.xiaofuge.domain.im.model.entity.BotTriggerEventEntity;

import java.util.List;

/**
 * IM Bot / Agent 绑定仓储接口（domain 定义、infrastructure 实现）
 * <p>
 * 配置数据流红线：Bot Token 哈希属领域数据存库，经本接口回传 domain，
 * 实现内不得引入额外数据源。
 */
public interface IImBotRepository {

    /**
     * 注册 Bot（tokenHash 为 Bot Token 的 SHA-256 摘要，明文不落库）
     */
    void insertBot(BotEntity bot, String tokenHash);

    /**
     * 按 Bot 标识查询
     *
     * @return Bot，不存在返回 null
     */
    BotEntity queryByBotId(String botId);

    /**
     * 按 Token 哈希查询（WS 握手鉴权用）
     *
     * @return Bot，不存在返回 null
     */
    BotEntity queryByTokenHash(String tokenHash);

    /**
     * 新增会话与 Bot 的绑定
     */
    void insertBinding(AgentBindingEntity binding);

    /**
     * 查询会话绑定的全部 Agent
     */
    List<AgentBindingEntity> queryBindingsByConversation(String conversationId);

    /**
     * 查询 Bot 被绑定到的全部会话（Bot 自查订阅面 / 断线重连恢复用）
     */
    List<AgentBindingEntity> queryBindingsByBot(String botId);

    /**
     * 追加触发事件（幂等：uk(bot_id, conversation_id, trigger_seq) 重复插入静默忽略）
     */
    void appendTrigger(BotTriggerEventEntity event);

    /**
     * 按 id 游标增量拉取 Bot 的触发事件（升序，id &gt; fromId）
     *
     * @param botId  Bot 标识
     * @param fromId 已处理的最大事件 id（首次传 0）
     * @param limit  单次上限
     */
    List<BotTriggerEventEntity> queryTriggersByBot(String botId, long fromId, int limit);

}
