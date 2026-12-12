package cn.xiaofuge.domain.im.service.message;

import cn.xiaofuge.domain.im.adapter.repository.IImMessageRepository;
import cn.xiaofuge.domain.im.model.entity.MessageCommandEntity;
import cn.xiaofuge.domain.im.model.entity.MessageEntity;
import cn.xiaofuge.domain.im.service.IImMessageService;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;

/**
 * IM 消息领域服务实现
 * <p>
 * seq 分配复用工程既有条带锁模式：固定 64 把锁按会话ID取模串行化同会话写入，
 * DB 侧 uk_conversation_seq (conversation_id, seq) 兜底并发（对齐 AGENTS.md 2.1）。
 * clientReqId 幂等：重复请求返回既有消息，不重复落库。
 */
@Slf4j
@Service
public class ImMessageService implements IImMessageService {

    /** 条带锁数量（固定 64 把，进程内） */
    private static final int STRIPE_COUNT = 64;

    private final ReentrantLock[] stripes;

    @Resource
    private IImMessageRepository imMessageRepository;

    public ImMessageService() {
        this.stripes = new ReentrantLock[STRIPE_COUNT];
        for (int i = 0; i < STRIPE_COUNT; i++) {
            stripes[i] = new ReentrantLock();
        }
    }

    @Override
    public MessageEntity append(MessageCommandEntity command) {
        if (null == command.getContent() || command.getContent().isBlank()) {
            throw new AppException(ResponseCode.IM_MESSAGE_EMPTY.getCode(), ResponseCode.IM_MESSAGE_EMPTY.getInfo());
        }
        if (command.getContent().length() > 8000) {
            throw new AppException(ResponseCode.IM_MESSAGE_TOO_LONG.getCode(), ResponseCode.IM_MESSAGE_TOO_LONG.getInfo());
        }
        // 幂等：clientReqId 已存在直接返回既有消息
        if (null != command.getClientReqId() && !command.getClientReqId().isBlank()) {
            MessageEntity exists = imMessageRepository.queryByReqId(command.getConversationId(), command.getClientReqId());
            if (null != exists) {
                return exists;
            }
        }
        ReentrantLock lock = stripes[Math.floorMod(command.getConversationId().hashCode(), STRIPE_COUNT)];
        lock.lock();
        try {
            long seq = imMessageRepository.queryMaxSeq(command.getConversationId()) + 1;
            MessageEntity message = MessageEntity.builder()
                    .conversationId(command.getConversationId())
                    .seq(seq)
                    .senderId(command.getSenderId())
                    .senderType(command.getSenderType())
                    .msgType(command.getMsgType())
                    .content(command.getContent())
                    .replyToSeq(command.getReplyToSeq())
                    .clientReqId(command.getClientReqId())
                    .createTime(new Date())
                    .build();
            imMessageRepository.appendMessage(message);
            log.info("消息已落库. conversationId={} seq={} sender={}",
                    message.getConversationId(), message.getSeq(), message.getSenderId());
            return message;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public long maxSeq(String conversationId) {
        return imMessageRepository.queryMaxSeq(conversationId);
    }

    @Override
    public List<MessageEntity> queryAfter(String conversationId, long fromSeq, int limit) {
        return imMessageRepository.queryBySeqGt(conversationId, fromSeq, limit);
    }

    @Override
    public List<MessageEntity> queryBefore(String conversationId, long beforeSeq, int limit) {
        // repository 返回不可变 List（Stream.toList()），排序前须拷贝
        List<MessageEntity> messages = new java.util.ArrayList<>(imMessageRepository.queryBySeqLt(conversationId, beforeSeq, limit));
        messages.sort((a, b) -> Long.compare(a.getSeq(), b.getSeq()));
        return messages;
    }

    @Override
    public MessageEntity queryLatest(String conversationId) {
        long seq = imMessageRepository.queryMaxSeq(conversationId);
        if (seq <= 0) {
            return null;
        }
        List<MessageEntity> messages = imMessageRepository.queryBySeqGt(conversationId, seq - 1, 1);
        return messages.isEmpty() ? null : messages.get(0);
    }

}
