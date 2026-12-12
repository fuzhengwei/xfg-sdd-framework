package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.ImMessagePO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * IM 消息 DAO
 */
@Mapper
public interface IImMessageDao {

    /** 追加消息 */
    void insert(ImMessagePO messagePO);

    /** 会话当前最大 seq */
    Long queryMaxSeq(String conversationId);

    /** seq 大于 fromSeq 的消息（升序，增量同步） */
    List<ImMessagePO> queryBySeqGt(@Param("conversationId") String conversationId,
                                   @Param("seq") long seq,
                                   @Param("limit") int limit);

    /** seq 小于 beforeSeq 的消息（降序，历史翻页） */
    List<ImMessagePO> queryBySeqLt(@Param("conversationId") String conversationId,
                                   @Param("seq") long seq,
                                   @Param("limit") int limit);

    /** 按客户端幂等请求 ID 查询 */
    ImMessagePO queryByReqId(@Param("conversationId") String conversationId,
                             @Param("reqId") String reqId);

}
