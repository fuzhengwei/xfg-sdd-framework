package cn.xiaofuge.domain.im.service;

import cn.xiaofuge.domain.im.model.entity.MessageCommandEntity;
import cn.xiaofuge.domain.im.model.entity.MessageEntity;

/**
 * IM 消息领域服务接口
 */
public interface IImMessageService {

    /**
     * 追加消息：固定条带锁（64 把，按会话ID取模）串行化同会话 seq 分配，
     * clientReqId 幂等去重（重复请求返回既有消息）
     *
     * @return 落库后的完整消息（含服务端 seq）
     */
    MessageEntity append(MessageCommandEntity command);

    /**
     * 会话当前最大 seq
     */
    long maxSeq(String conversationId);

    /**
     * seq 大于 fromSeq 的消息（升序，增量同步）
     */
    java.util.List<MessageEntity> queryAfter(String conversationId, long fromSeq, int limit);

    /**
     * seq 小于 beforeSeq 的消息（降序，历史翻页）
     */
    java.util.List<MessageEntity> queryBefore(String conversationId, long beforeSeq, int limit);

    /**
     * 会话内最后一条消息（会话列表摘要展示用；无消息返回 null）
     */
    MessageEntity queryLatest(String conversationId);

}
