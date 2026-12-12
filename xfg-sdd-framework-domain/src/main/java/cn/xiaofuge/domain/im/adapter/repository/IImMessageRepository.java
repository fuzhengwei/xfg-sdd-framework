package cn.xiaofuge.domain.im.adapter.repository;

import cn.xiaofuge.domain.im.model.entity.MessageEntity;

import java.util.List;

/**
 * IM 消息仓储接口（domain 定义、infrastructure 实现）
 * <p>
 * DB 侧 UNIQUE KEY uk_conversation_seq (conversation_id, seq) 兜底并发写入。
 */
public interface IImMessageRepository {

    /**
     * 追加消息
     */
    void appendMessage(MessageEntity message);

    /**
     * 查询会话当前最大 seq（无消息返回 0）
     */
    long queryMaxSeq(String conversationId);

    /**
     * 查询 seq 大于 fromSeq 的消息（升序，增量同步用）
     */
    List<MessageEntity> queryBySeqGt(String conversationId, long fromSeq, int limit);

    /**
     * 查询 seq 小于 beforeSeq 的消息（降序返回，历史向上翻页用）
     */
    List<MessageEntity> queryBySeqLt(String conversationId, long beforeSeq, int limit);

    /**
     * 按客户端幂等请求 ID 查询（reqId 去重）
     *
     * @return 消息，不存在返回 null
     */
    MessageEntity queryByReqId(String conversationId, String clientReqId);

}
