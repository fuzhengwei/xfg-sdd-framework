package cn.xiaofuge.domain.im.service.bot;

import cn.xiaofuge.domain.im.adapter.port.IImPushPort;
import cn.xiaofuge.domain.im.adapter.repository.IImBotRepository;
import cn.xiaofuge.domain.im.adapter.repository.IImConversationRepository;
import cn.xiaofuge.domain.im.model.entity.AgentBindingEntity;
import cn.xiaofuge.domain.im.model.entity.BotEntity;
import cn.xiaofuge.domain.im.model.entity.BotRegisterResultEntity;
import cn.xiaofuge.domain.im.model.entity.BotTriggerEventEntity;
import cn.xiaofuge.domain.im.model.entity.ImEventEntity;
import cn.xiaofuge.domain.im.model.entity.MessageEntity;
import cn.xiaofuge.domain.im.model.valobj.TriggerPolicyEnumVO;
import cn.xiaofuge.domain.im.service.IImBotService;
import cn.xiaofuge.domain.im.service.IImConversationService;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * IM Bot / Agent 绑定领域服务实现
 * <p>
 * Bot Token 明文只在注册响应中出现一次，库内仅存 SHA-256 摘要；
 * 触发判定归平台（TriggerPolicyEnumVO.matches），执行归 harness。
 */
@Slf4j
@Service
public class ImBotService implements IImBotService {

    @Resource
    private IImBotRepository imBotRepository;
    @Resource
    private IImConversationRepository imConversationRepository;
    @Resource
    private IImConversationService imConversationService;
    @Resource
    private IImPushPort imPushPort;

    @Override
    public BotRegisterResultEntity register(String ownerUserId, String name, String endpointDesc) {
        String botId = "bot_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String botToken = "imbt_" + UUID.randomUUID() + UUID.randomUUID().toString().replace("-", "");
        imBotRepository.insertBot(BotEntity.builder()
                .botId(botId)
                .ownerUserId(ownerUserId)
                .name(name)
                .endpointDesc(endpointDesc)
                .status("ACTIVE")
                .build(), sha256(botToken));
        log.info("Bot 注册成功. botId={} ownerUserId={}", botId, ownerUserId);
        return BotRegisterResultEntity.builder()
                .botId(botId)
                .botToken(botToken)
                .build();
    }

    @Override
    public void bind(String conversationId, String botId, TriggerPolicyEnumVO policy, String operatorUserId) {
        // 归属校验：操作者必须是会话管理员（不泄露会话存在性）
        imConversationService.requireManagerConversation(conversationId, operatorUserId);
        BotEntity bot = imBotRepository.queryByBotId(botId);
        if (null == bot || !"ACTIVE".equals(bot.getStatus())) {
            throw new AppException(ResponseCode.IM_BOT_NOT_EXIST.getCode(), ResponseCode.IM_BOT_NOT_EXIST.getInfo());
        }
        List<AgentBindingEntity> bindings = imBotRepository.queryBindingsByConversation(conversationId);
        boolean duplicated = bindings.stream()
                .anyMatch(b -> b.getBotId().equals(botId) && "ACTIVE".equals(b.getStatus()));
        if (duplicated) {
            throw new AppException(ResponseCode.IM_BINDING_EXISTS.getCode(), ResponseCode.IM_BINDING_EXISTS.getInfo());
        }
        imBotRepository.insertBinding(AgentBindingEntity.builder()
                .conversationId(conversationId)
                .botId(botId)
                .triggerPolicy(policy)
                .status("ACTIVE")
                .build());
        // Bot 入会即成为会话成员（与人类成员一视同仁）
        if (null == imConversationRepository.queryMember(conversationId, botId, cn.xiaofuge.domain.im.model.valobj.MemberTypeEnumVO.BOT)) {
            imConversationRepository.insertMember(cn.xiaofuge.domain.im.model.entity.ConversationMemberEntity.builder()
                    .conversationId(conversationId)
                    .memberId(botId)
                    .memberType(cn.xiaofuge.domain.im.model.valobj.MemberTypeEnumVO.BOT)
                    .role(cn.xiaofuge.domain.im.model.valobj.MemberRoleEnumVO.MEMBER)
                    .build());
        }
        log.info("Agent 绑定成功. conversationId={} botId={} policy={}", conversationId, botId, policy);
    }

    @Override
    public List<AgentBindingEntity> bindingsOfConversation(String conversationId) {
        return imBotRepository.queryBindingsByConversation(conversationId);
    }

    @Override
    public List<AgentBindingEntity> bindingsOfBot(String botId) {
        return imBotRepository.queryBindingsByBot(botId);
    }

    @Override
    public void triggerOnMessage(MessageEntity message) {
        // 防 Agent 回声死循环：触发判定只面向人类消息。
        // BOT 发送的消息（含 Bot 回复、Bot 间消息）一律不触发，否则 AUTO 策略下
        // Bot 回复会再次命中自身策略形成死循环，Bot A 提及 @botB 也会误触发 B。
        if (cn.xiaofuge.domain.im.model.valobj.MemberTypeEnumVO.BOT == message.getSenderType()) {
            log.debug("BOT 发送的消息不参与 Agent 触发判定. conversationId={} seq={} bot={}",
                    message.getConversationId(), message.getSeq(), message.getSenderId());
            return;
        }
        // 表情回应不是对话内容，不触发 Agent（否则 AUTO 策略下点个表情也会唤起 Agent）
        if (cn.xiaofuge.domain.im.model.valobj.MessageTypeEnumVO.REACTION == message.getMsgType()
                || cn.xiaofuge.domain.im.model.valobj.MessageTypeEnumVO.FORWARDED == message.getMsgType()) {
            log.debug("REACTION/FORWARDED 消息不参与 Agent 触发判定. conversationId={} seq={}",
                    message.getConversationId(), message.getSeq());
            return;
        }
        List<AgentBindingEntity> bindings =
                imBotRepository.queryBindingsByConversation(message.getConversationId());
        for (AgentBindingEntity binding : bindings) {
            if (!"ACTIVE".equals(binding.getStatus())) {
                continue;
            }
            BotEntity bot = imBotRepository.queryByBotId(binding.getBotId());
            if (null == bot || !"ACTIVE".equals(bot.getStatus())) {
                continue;
            }
            // 策略判定归平台；AUTO 二期再做合并窗口，当前等价即时触发
            boolean hit = binding.getTriggerPolicy().matches(message.getContent(), bot.getName(), bot.getBotId());
            if (!hit) {
                continue;
            }
            // 先落库（可补拉的持久事实），后尽力 WS 推送（仅加速）：
            // Bot 离线时推送丢失，Agent 重连后按 id 游标补拉触发事件兜底。
            imBotRepository.appendTrigger(BotTriggerEventEntity.builder()
                    .botId(bot.getBotId())
                    .conversationId(message.getConversationId())
                    .triggerSeq(message.getSeq())
                    .policy(binding.getTriggerPolicy().getCode())
                    .build());
            imPushPort.sendToBot(bot.getBotId(), ImEventEntity.of("AGENT_TRIGGERED", Map.of(
                    "conversationId", message.getConversationId(),
                    "botId", bot.getBotId(),
                    "triggerSeq", message.getSeq(),
                    "triggerMessage", message.getContent()
            )));
            log.info("Agent 触发事件已落库并下发. conversationId={} botId={} seq={}",
                    message.getConversationId(), bot.getBotId(), message.getSeq());
        }
    }

    @Override
    public List<BotTriggerEventEntity> triggersOfBot(String botId, long fromId, int limit) {
        int capped = Math.max(1, Math.min(limit <= 0 ? 50 : limit, 200));
        return imBotRepository.queryTriggersByBot(botId, Math.max(0, fromId), capped);
    }

    @Override
    public boolean isOnline(String botId) {
        return imPushPort.isOnline(cn.xiaofuge.domain.im.model.valobj.MemberIdVO.builder()
                .id(botId)
                .type(cn.xiaofuge.domain.im.model.valobj.MemberTypeEnumVO.BOT)
                .build());
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new AppException("0001", "SHA-256 不可用", e);
        }
    }

}
