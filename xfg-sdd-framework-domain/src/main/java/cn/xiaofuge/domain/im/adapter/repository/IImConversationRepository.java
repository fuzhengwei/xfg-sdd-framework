package cn.xiaofuge.domain.im.adapter.repository;

import cn.xiaofuge.domain.im.model.entity.ConversationEntity;
import cn.xiaofuge.domain.im.model.entity.ConversationMemberEntity;
import cn.xiaofuge.domain.im.model.valobj.MemberTypeEnumVO;

import java.util.List;

/**
 * IM 会话仓储接口（domain 定义、infrastructure 实现）
 */
public interface IImConversationRepository {

    /**
     * 创建会话（conversationId 由 domain 生成）
     */
    void insertConversation(ConversationEntity conversation);

    /**
     * 按会话ID查询
     *
     * @return 会话，不存在返回 null
     */
    ConversationEntity queryConversation(String conversationId);

    /**
     * 按单聊去重键查询
     *
     * @return 会话，不存在返回 null
     */
    ConversationEntity queryByPairKey(String pairKey);

    /**
     * 新增会话成员
     */
    void insertMember(ConversationMemberEntity member);

    /**
     * 查询会话全部成员
     */
    List<ConversationMemberEntity> queryMembers(String conversationId);

    /**
     * 查询单个成员
     *
     * @return 成员记录，不存在返回 null
     */
    ConversationMemberEntity queryMember(String conversationId, String memberId, MemberTypeEnumVO memberType);

    /**
     * 查询用户参与的全部会话（member_type=USER）
     */
    List<ConversationEntity> queryConversationsOfUser(String userId);

    /**
     * 更新会话名称（群聊改名）
     */
    void updateName(String conversationId, String name);

}
