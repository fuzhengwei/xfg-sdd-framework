package cn.xiaofuge.domain.im.service.socket;

import cn.xiaofuge.domain.im.adapter.port.IImPushPort;
import cn.xiaofuge.domain.im.adapter.repository.IImConversationRepository;
import cn.xiaofuge.domain.im.model.entity.ConversationMemberEntity;
import cn.xiaofuge.domain.im.model.entity.ImEventEntity;
import cn.xiaofuge.domain.im.model.entity.MessageCommandEntity;
import cn.xiaofuge.domain.im.model.entity.MessageEntity;
import cn.xiaofuge.domain.im.model.entity.SocketCommandEntity;
import cn.xiaofuge.domain.im.model.valobj.MemberIdVO;
import cn.xiaofuge.domain.im.model.valobj.MemberTypeEnumVO;
import cn.xiaofuge.domain.im.model.valobj.MessageTypeEnumVO;
import cn.xiaofuge.domain.im.service.IImBotService;
import cn.xiaofuge.domain.im.service.IImConversationService;
import cn.xiaofuge.domain.im.service.IImMessageService;
import cn.xiaofuge.domain.im.service.IImSocketService;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Socket 入站业务分发实现
 * <p>
 * 只做指令到领域能力的分发（等价于 trigger 的转发角色）：
 * MSG_SEND = 成员校验 → 追加消息 → 在线广播 → Agent 触发判定；
 * MSG_SYNC = 成员校验 → 按 seq 游标增量返回。
 */
@Slf4j
@Service
public class ImSocketService implements IImSocketService {

    @Resource
    private IImConversationService imConversationService;
    @Resource
    private IImMessageService imMessageService;
    @Resource
    private IImBotService imBotService;
    @Resource
    private IImPushPort imPushPort;
    @Resource
    private IImConversationRepository imConversationRepository;

    @Override
    public ImEventEntity dispatch(SocketCommandEntity command, MemberIdVO principal) {
        String type = null == command.getType() ? "" : command.getType().toUpperCase();
        return switch (type) {
            case "MSG_SEND" -> onSend(command, principal);
            case "MSG_SYNC" -> onSync(command, principal);
            case "PING" -> ImEventEntity.of("PONG", Map.of("reqId", str(command.getReqId()), "serverTs", System.currentTimeMillis()));
            default -> error(command.getReqId(), ResponseCode.ILLEGAL_PARAMETER.getCode(), "未知指令类型: " + type);
        };
    }

    private ImEventEntity onSend(SocketCommandEntity command, MemberIdVO principal) {
        Map<String, Object> payload = null == command.getPayload() ? Map.of() : command.getPayload();
        String conversationId = str(payload.get("conversationId"));
        // 成员校验（不泄露存在性）
        imConversationService.requireMemberConversation(conversationId, principal);
        MessageCommandEntity commandEntity = MessageCommandEntity.builder()
                .conversationId(conversationId)
                .senderId(principal.getId())
                .senderType(principal.getType())
                .msgType(MessageTypeEnumVO.valueOfCode(str(payload.getOrDefault("msgType", "TEXT"))))
                .content(str(payload.get("content")))
                .replyToSeq(longOf(payload.get("replyToSeq")))
                .clientReqId(str(payload.getOrDefault("clientReqId", command.getReqId())))
                .build();
        MessageEntity message = imMessageService.append(commandEntity);
        // 广播给全部在线成员（含发送者多端）
        broadcastMessage(conversationId, message);
        // Agent 触发判定（平台归判定，执行归 harness）
        imBotService.triggerOnMessage(message);
        return messageCreatedEvent(command.getReqId(), message);
    }

    private ImEventEntity onSync(SocketCommandEntity command, MemberIdVO principal) {
        Map<String, Object> payload = null == command.getPayload() ? Map.of() : command.getPayload();
        String conversationId = str(payload.get("conversationId"));
        imConversationService.requireMemberConversation(conversationId, principal);
        long fromSeq = longOf(payload.getOrDefault("lastSeq", 0));
        List<MessageEntity> messages = imMessageService.queryAfter(conversationId, fromSeq, 200);
        Map<String, Object> eventPayload = new HashMap<>();
        eventPayload.put("reqId", str(command.getReqId()));
        eventPayload.put("conversationId", conversationId);
        eventPayload.put("messages", toPayloads(messages));
        return ImEventEntity.of("MSG_SYNC_DELTA", eventPayload);
    }

    private void broadcastMessage(String conversationId, MessageEntity message) {
        List<ConversationMemberEntity> members = imConversationRepository.queryMembers(conversationId);
        List<MemberIdVO> memberIds = new ArrayList<>();
        for (ConversationMemberEntity member : members) {
            memberIds.add(MemberIdVO.builder()
                    .id(member.getMemberId())
                    .type(member.getMemberType())
                    .build());
        }
        imPushPort.broadcast(memberIds, messageCreatedEvent(null, message), null);
    }

    /**
     * MessageEntity → 事件负载（domain 内统一转换，Netty 编解码只做序列化）
     */
    public static Map<String, Object> toPayload(MessageEntity message) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("conversationId", message.getConversationId());
        payload.put("seq", message.getSeq());
        payload.put("senderId", message.getSenderId());
        payload.put("senderType", message.getSenderType().getCode());
        payload.put("msgType", message.getMsgType().getCode());
        payload.put("content", message.getContent());
        payload.put("replyToSeq", message.getReplyToSeq());
        payload.put("clientReqId", message.getClientReqId());
        payload.put("createTime", Objects.isNull(message.getCreateTime()) ? null : message.getCreateTime().getTime());
        return payload;
    }

    public static List<Map<String, Object>> toPayloads(List<MessageEntity> messages) {
        return messages.stream().map(ImSocketService::toPayload).toList();
    }

    public static ImEventEntity messageCreatedEvent(String reqId, MessageEntity message) {
        Map<String, Object> payload = toPayload(message);
        if (null != reqId) {
            payload.put("reqId", reqId);
        }
        return ImEventEntity.of("MSG_CREATED", payload);
    }

    public static ImEventEntity error(String reqId, String code, String info) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("reqId", str(reqId));
        payload.put("code", code);
        payload.put("info", info);
        return ImEventEntity.of("ERROR", payload);
    }

    private static String str(Object value) {
        return null == value ? null : String.valueOf(value);
    }

    private static long longOf(Object value) {
        if (null == value) {
            return 0L;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

}
