package cn.xiaofuge.domain.im.service;

import cn.xiaofuge.domain.im.model.aggregate.ConversationAggregate;
import cn.xiaofuge.domain.im.model.entity.ConversationEntity;
import cn.xiaofuge.domain.im.model.entity.ConversationMemberEntity;
import cn.xiaofuge.domain.im.model.valobj.MemberIdVO;

import java.util.List;

/**
 * IM 会话领域服务接口
 */
public interface IImConversationService {

    /**
     * 创建单聊（需双方为已同意好友；pairKey 去重，重复创建返回既有会话）
     */
    ConversationEntity createSingle(String userId, String targetUserId);

    /**
     * 创建群聊（创建者为 OWNER，可同时邀请若干好友）
     */
    ConversationEntity createGroup(String userId, String name, List<String> memberUserIds);

    /**
     * 创建 Agent 协作会话（发起人为 OWNER；好友授权与 Bot 绑定走独立接口）
     */
    ConversationEntity createAgent(String userId, String name);

    /**
     * 邀请成员（微信群语义：会话内任意成员可邀请；非成员抛 IM_NOT_MEMBER）
     */
    void inviteMembers(String conversationId, String operatorUserId, List<MemberIdVO> invitees);

    /**
     * 修改群聊名称（微信群语义：群主/管理员可改；名称 trim 后需 1-32 字）
     *
     * @return 更新后的会话实体
     */
    ConversationEntity renameGroup(String conversationId, String operatorUserId, String newName);

    /**
     * 查询会话聚合（会话 + 全部成员）
     *
     * @return 聚合，会话不存在返回 null
     */
    ConversationAggregate queryAggregate(String conversationId);

    /**
     * 我参与的会话列表
     */
    List<ConversationEntity> listMine(String userId);

    /**
     * 会话成员列表
     */
    List<ConversationMemberEntity> listMembers(String conversationId);

    /**
     * 会话 + 成员双重校验（存在性不泄露：会话不存在与非成员统一抛"会话不存在"）
     *
     * @return 会话实体
     */
    ConversationEntity requireMemberConversation(String conversationId, MemberIdVO member);

    /**
     * 要求操作者是会话管理员（OWNER/ADMIN），否则抛 IM_FORBIDDEN
     *
     * @return 会话实体
     */
    ConversationEntity requireManagerConversation(String conversationId, String operatorUserId);

}
