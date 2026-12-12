package cn.xiaofuge.infrastructure.adapter.repository;

import cn.xiaofuge.domain.im.adapter.repository.IImConversationRepository;
import cn.xiaofuge.domain.im.model.entity.ConversationEntity;
import cn.xiaofuge.domain.im.model.entity.ConversationMemberEntity;
import cn.xiaofuge.domain.im.model.valobj.ConversationTypeEnumVO;
import cn.xiaofuge.domain.im.model.valobj.MemberRoleEnumVO;
import cn.xiaofuge.domain.im.model.valobj.MemberTypeEnumVO;
import cn.xiaofuge.infrastructure.dao.IImConversationDao;
import cn.xiaofuge.infrastructure.dao.IImConversationMemberDao;
import cn.xiaofuge.infrastructure.dao.po.ImConversationMemberPO;
import cn.xiaofuge.infrastructure.dao.po.ImConversationPO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * IM 会话仓储实现（实现 domain 接口）
 */
@Repository
public class ImConversationRepository implements IImConversationRepository {

    @Resource
    private IImConversationDao imConversationDao;
    @Resource
    private IImConversationMemberDao imConversationMemberDao;

    @Override
    public void insertConversation(ConversationEntity conversation) {
        imConversationDao.insert(ImConversationPO.builder()
                .conversationId(conversation.getConversationId())
                .type(conversation.getType().getCode())
                .name(conversation.getName())
                .ownerId(conversation.getOwnerId())
                .pairKey(conversation.getPairKey())
                .build());
    }

    @Override
    public ConversationEntity queryConversation(String conversationId) {
        ImConversationPO conversationPO = imConversationDao.queryByConversationId(conversationId);
        return null == conversationPO ? null : toConversationEntity(conversationPO);
    }

    @Override
    public ConversationEntity queryByPairKey(String pairKey) {
        ImConversationPO conversationPO = imConversationDao.queryByPairKey(pairKey);
        return null == conversationPO ? null : toConversationEntity(conversationPO);
    }

    @Override
    public void insertMember(ConversationMemberEntity member) {
        imConversationMemberDao.insert(ImConversationMemberPO.builder()
                .conversationId(member.getConversationId())
                .memberId(member.getMemberId())
                .memberType(member.getMemberType().getCode())
                .role(member.getRole().getCode())
                .build());
    }

    @Override
    public List<ConversationMemberEntity> queryMembers(String conversationId) {
        return imConversationMemberDao.queryMembers(conversationId).stream().map(this::toMemberEntity).toList();
    }

    @Override
    public ConversationMemberEntity queryMember(String conversationId, String memberId, MemberTypeEnumVO memberType) {
        ImConversationMemberPO memberPO = imConversationMemberDao.queryMember(ImConversationMemberPO.builder()
                .conversationId(conversationId)
                .memberId(memberId)
                .memberType(memberType.getCode())
                .build());
        return null == memberPO ? null : toMemberEntity(memberPO);
    }

    @Override
    public List<ConversationEntity> queryConversationsOfUser(String userId) {
        return imConversationDao.queryConversationsOfUser(userId).stream().map(this::toConversationEntity).toList();
    }

    @Override
    public void updateName(String conversationId, String name) {
        imConversationDao.updateName(ImConversationPO.builder()
                .conversationId(conversationId)
                .name(name)
                .build());
    }

    private ConversationEntity toConversationEntity(ImConversationPO po) {
        return ConversationEntity.builder()
                .conversationId(po.getConversationId())
                .type(ConversationTypeEnumVO.valueOfCode(po.getType()))
                .name(po.getName())
                .ownerId(po.getOwnerId())
                .pairKey(po.getPairKey())
                .createTime(po.getCreateTime())
                .build();
    }

    private ConversationMemberEntity toMemberEntity(ImConversationMemberPO po) {
        return ConversationMemberEntity.builder()
                .conversationId(po.getConversationId())
                .memberId(po.getMemberId())
                .memberType(MemberTypeEnumVO.valueOfCode(po.getMemberType()))
                .role(MemberRoleEnumVO.valueOfCode(po.getRole()))
                .build();
    }

}
