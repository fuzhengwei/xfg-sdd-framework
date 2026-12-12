package cn.xiaofuge.infrastructure.adapter.repository;

import cn.xiaofuge.domain.im.adapter.repository.IImMessageRepository;
import cn.xiaofuge.domain.im.model.entity.MessageEntity;
import cn.xiaofuge.domain.im.model.valobj.MessageTypeEnumVO;
import cn.xiaofuge.domain.im.model.valobj.MemberTypeEnumVO;
import cn.xiaofuge.infrastructure.dao.IImMessageDao;
import cn.xiaofuge.infrastructure.dao.po.ImMessagePO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * IM 消息仓储实现（实现 domain 接口）
 */
@Repository
public class ImMessageRepository implements IImMessageRepository {

    @Resource
    private IImMessageDao imMessageDao;

    @Override
    public void appendMessage(MessageEntity message) {
        imMessageDao.insert(ImMessagePO.builder()
                .conversationId(message.getConversationId())
                .seq(message.getSeq())
                .senderId(message.getSenderId())
                .senderType(message.getSenderType().getCode())
                .msgType(message.getMsgType().getCode())
                .content(message.getContent())
                .replyToSeq(message.getReplyToSeq())
                .reqId(message.getClientReqId())
                .build());
    }

    @Override
    public long queryMaxSeq(String conversationId) {
        Long maxSeq = imMessageDao.queryMaxSeq(conversationId);
        return null == maxSeq ? 0L : maxSeq;
    }

    @Override
    public List<MessageEntity> queryBySeqGt(String conversationId, long fromSeq, int limit) {
        return imMessageDao.queryBySeqGt(conversationId, fromSeq, limit)
                .stream().map(this::toEntity).toList();
    }

    @Override
    public List<MessageEntity> queryBySeqLt(String conversationId, long beforeSeq, int limit) {
        return imMessageDao.queryBySeqLt(conversationId, beforeSeq, limit)
                .stream().map(this::toEntity).toList();
    }

    @Override
    public MessageEntity queryByReqId(String conversationId, String clientReqId) {
        ImMessagePO messagePO = imMessageDao.queryByReqId(conversationId, clientReqId);
        return null == messagePO ? null : toEntity(messagePO);
    }

    private MessageEntity toEntity(ImMessagePO po) {
        return MessageEntity.builder()
                .conversationId(po.getConversationId())
                .seq(po.getSeq())
                .senderId(po.getSenderId())
                .senderType(MemberTypeEnumVO.valueOfCode(po.getSenderType()))
                .msgType(MessageTypeEnumVO.valueOfCode(po.getMsgType()))
                .content(po.getContent())
                .replyToSeq(po.getReplyToSeq())
                .clientReqId(po.getReqId())
                .createTime(po.getCreateTime())
                .build();
    }

}
