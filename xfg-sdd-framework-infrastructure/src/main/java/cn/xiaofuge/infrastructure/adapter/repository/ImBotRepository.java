package cn.xiaofuge.infrastructure.adapter.repository;

import cn.xiaofuge.domain.im.adapter.repository.IImBotRepository;
import cn.xiaofuge.domain.im.model.entity.AgentBindingEntity;
import cn.xiaofuge.domain.im.model.entity.BotEntity;
import cn.xiaofuge.domain.im.model.entity.BotTriggerEventEntity;
import cn.xiaofuge.domain.im.model.valobj.TriggerPolicyEnumVO;
import cn.xiaofuge.infrastructure.dao.IImAgentBindingDao;
import cn.xiaofuge.infrastructure.dao.IImBotDao;
import cn.xiaofuge.infrastructure.dao.IImBotTriggerDao;
import cn.xiaofuge.infrastructure.dao.po.ImAgentBindingPO;
import cn.xiaofuge.infrastructure.dao.po.ImBotPO;
import cn.xiaofuge.infrastructure.dao.po.ImBotTriggerPO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * IM Bot / Agent 绑定仓储实现（实现 domain 接口）
 */
@Repository
public class ImBotRepository implements IImBotRepository {

    @Resource
    private IImBotDao imBotDao;
    @Resource
    private IImAgentBindingDao imAgentBindingDao;
    @Resource
    private IImBotTriggerDao imBotTriggerDao;

    @Override
    public void insertBot(BotEntity bot, String tokenHash) {
        imBotDao.insert(ImBotPO.builder()
                .botId(bot.getBotId())
                .ownerUserId(bot.getOwnerUserId())
                .name(bot.getName())
                .endpointDesc(bot.getEndpointDesc())
                .tokenHash(tokenHash)
                .status(bot.getStatus())
                .build());
    }

    @Override
    public BotEntity queryByBotId(String botId) {
        ImBotPO botPO = imBotDao.queryByBotId(botId);
        return null == botPO ? null : toEntity(botPO);
    }

    @Override
    public BotEntity queryByTokenHash(String tokenHash) {
        ImBotPO botPO = imBotDao.queryByTokenHash(tokenHash);
        return null == botPO ? null : toEntity(botPO);
    }

    @Override
    public void insertBinding(AgentBindingEntity binding) {
        imAgentBindingDao.insert(ImAgentBindingPO.builder()
                .conversationId(binding.getConversationId())
                .botId(binding.getBotId())
                .triggerPolicy(binding.getTriggerPolicy().getCode())
                .status(binding.getStatus())
                .build());
    }

    @Override
    public List<AgentBindingEntity> queryBindingsByConversation(String conversationId) {
        return imAgentBindingDao.queryBindingsByConversation(conversationId).stream().map(this::toBindingEntity).toList();
    }

    @Override
    public List<AgentBindingEntity> queryBindingsByBot(String botId) {
        return imAgentBindingDao.queryBindingsByBot(botId).stream().map(this::toBindingEntity).toList();
    }

    @Override
    public void appendTrigger(BotTriggerEventEntity event) {
        imBotTriggerDao.insertIgnore(ImBotTriggerPO.builder()
                .botId(event.getBotId())
                .conversationId(event.getConversationId())
                .triggerSeq(event.getTriggerSeq())
                .policy(event.getPolicy())
                .build());
    }

    @Override
    public List<BotTriggerEventEntity> queryTriggersByBot(String botId, long fromId, int limit) {
        return imBotTriggerDao.queryByBot(botId, fromId, limit).stream().map(this::toTriggerEntity).toList();
    }

    private BotTriggerEventEntity toTriggerEntity(ImBotTriggerPO po) {
        return BotTriggerEventEntity.builder()
                .id(po.getId())
                .botId(po.getBotId())
                .conversationId(po.getConversationId())
                .triggerSeq(po.getTriggerSeq())
                .policy(po.getPolicy())
                .createTime(po.getCreateTime())
                .build();
    }

    private BotEntity toEntity(ImBotPO po) {
        return BotEntity.builder()
                .botId(po.getBotId())
                .ownerUserId(po.getOwnerUserId())
                .name(po.getName())
                .endpointDesc(po.getEndpointDesc())
                .status(po.getStatus())
                .build();
    }

    private AgentBindingEntity toBindingEntity(ImAgentBindingPO po) {
        return AgentBindingEntity.builder()
                .conversationId(po.getConversationId())
                .botId(po.getBotId())
                .triggerPolicy(TriggerPolicyEnumVO.valueOfCode(po.getTriggerPolicy()))
                .status(po.getStatus())
                .build();
    }

}
