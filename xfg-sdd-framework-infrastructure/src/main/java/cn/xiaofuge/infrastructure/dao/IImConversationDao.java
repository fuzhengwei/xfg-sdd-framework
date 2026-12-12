package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.ImConversationPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * IM 会话 DAO
 */
@Mapper
public interface IImConversationDao {

    /** 新增会话 */
    void insert(ImConversationPO conversationPO);

    /** 按会话ID查询 */
    ImConversationPO queryByConversationId(String conversationId);

    /** 按单聊去重键查询 */
    ImConversationPO queryByPairKey(String pairKey);

    /** 查询用户参与的全部会话 */
    java.util.List<ImConversationPO> queryConversationsOfUser(String userId);

    /** 更新会话名称（群聊改名） */
    void updateName(ImConversationPO conversationPO);

}
