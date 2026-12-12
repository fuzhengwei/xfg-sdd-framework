package cn.xiaofuge.domain.im.service.bot;

import cn.xiaofuge.domain.im.adapter.port.IImPushPort;
import cn.xiaofuge.domain.im.adapter.repository.IImBotRepository;
import cn.xiaofuge.domain.im.adapter.repository.IImConversationRepository;
import cn.xiaofuge.domain.im.model.entity.AgentBindingEntity;
import cn.xiaofuge.domain.im.model.entity.BotEntity;
import cn.xiaofuge.domain.im.model.entity.MessageEntity;
import cn.xiaofuge.domain.im.model.valobj.MemberTypeEnumVO;
import cn.xiaofuge.domain.im.model.valobj.MessageTypeEnumVO;
import cn.xiaofuge.domain.im.model.valobj.TriggerPolicyEnumVO;
import cn.xiaofuge.domain.im.service.IImConversationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Agent 触发判定回声防护单测（纯领域，不依赖 Spring）
 * <p>
 * 核心约定：触发判定只面向人类消息——BOT 发送的消息（Bot 回复/多 Agent 互发）
 * 一律不参与触发判定，防止 AUTO 策略下 Bot 自答自触发死循环、Bot 间 @ 互引爆。
 */
@ExtendWith(MockitoExtension.class)
class ImBotServiceEchoTriggerTest {

    private static final String CONV = "conv_test_001";
    private static final String BOT_A = "bot_aaa";
    private static final String BOT_A_NAME = "DeepSeek助手";

    @Mock
    private IImBotRepository imBotRepository;

    @Mock
    private IImConversationRepository imConversationRepository;

    @Mock
    private IImConversationService imConversationService;

    @Mock
    private IImPushPort imPushPort;

    private ImBotService imBotService;

    @BeforeEach
    void setUp() throws Exception {
        imBotService = new ImBotService();
        inject("imBotRepository", imBotRepository);
        inject("imConversationRepository", imConversationRepository);
        inject("imConversationService", imConversationService);
        inject("imPushPort", imPushPort);
    }

    private void inject(String fieldName, Object value) throws Exception {
        Field field = ImBotService.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(imBotService, value);
    }

    private MessageEntity message(MemberTypeEnumVO senderType, String content) {
        return MessageEntity.builder()
                .conversationId(CONV)
                .seq(10L)
                .senderId(MemberTypeEnumVO.BOT == senderType ? BOT_A : "xiaofuge")
                .senderType(senderType)
                .msgType(MessageTypeEnumVO.TEXT)
                .content(content)
                .build();
    }

    private void stubAutoBinding(BotEntity bot) {
        when(imBotRepository.queryBindingsByConversation(CONV)).thenReturn(List.of(
                AgentBindingEntity.builder()
                        .conversationId(CONV)
                        .botId(BOT_A)
                        .triggerPolicy(TriggerPolicyEnumVO.AUTO)
                        .status("ACTIVE")
                        .build()));
        when(imBotRepository.queryByBotId(BOT_A)).thenReturn(bot);
    }

    @Test
    @DisplayName("BOT 发送的消息不触发任何 Agent（回声防护）")
    void botMessage_shouldNotTrigger() {
        // 不打任何桩：防护应在触达仓库层之前短路返回
        imBotService.triggerOnMessage(message(MemberTypeEnumVO.BOT, "@" + BOT_A_NAME + " 帮我看看"));
        verify(imBotRepository, never()).queryBindingsByConversation(anyString());
        verify(imBotRepository, never()).appendTrigger(any());
        verifyNoInteractions(imPushPort);
    }

    @Test
    @DisplayName("人类消息命中策略 → 先落库触发事件，再下发 AGENT_TRIGGERED")
    void userMessage_hitPolicy_shouldPersistAndTrigger() {
        stubAutoBinding(activeBot());
        imBotService.triggerOnMessage(message(MemberTypeEnumVO.USER, "你好，帮忙总结一下"));
        org.mockito.ArgumentCaptor<cn.xiaofuge.domain.im.model.entity.BotTriggerEventEntity> captor =
                org.mockito.ArgumentCaptor.forClass(cn.xiaofuge.domain.im.model.entity.BotTriggerEventEntity.class);
        verify(imBotRepository).appendTrigger(captor.capture());
        org.junit.jupiter.api.Assertions.assertEquals(BOT_A, captor.getValue().getBotId());
        org.junit.jupiter.api.Assertions.assertEquals(CONV, captor.getValue().getConversationId());
        org.junit.jupiter.api.Assertions.assertEquals(10L, captor.getValue().getTriggerSeq());
        org.junit.jupiter.api.Assertions.assertEquals("AUTO", captor.getValue().getPolicy());
        verify(imPushPort).sendToBot(eq(BOT_A), any());
    }

    @Test
    @DisplayName("人类消息未命中策略 → 不触发")
    void userMessage_policyMiss_shouldNotTrigger() {
        when(imBotRepository.queryBindingsByConversation(CONV)).thenReturn(List.of(
                AgentBindingEntity.builder()
                        .conversationId(CONV)
                        .botId(BOT_A)
                        .triggerPolicy(TriggerPolicyEnumVO.AT_MENTION)
                        .status("ACTIVE")
                        .build()));
        when(imBotRepository.queryByBotId(BOT_A)).thenReturn(activeBot());
        imBotService.triggerOnMessage(message(MemberTypeEnumVO.USER, "普通发言，不提及机器人"));
        verify(imPushPort, never()).sendToBot(anyString(), any());
    }

    private BotEntity activeBot() {
        return BotEntity.builder()
                .botId(BOT_A)
                .ownerUserId("xiaofuge")
                .name(BOT_A_NAME)
                .status("ACTIVE")
                .build();
    }

}
