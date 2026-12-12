package cn.xiaofuge.domain.im.service.conversation;

import cn.xiaofuge.domain.im.adapter.repository.IImConversationRepository;
import cn.xiaofuge.domain.im.adapter.repository.IImFriendRepository;
import cn.xiaofuge.domain.im.model.aggregate.ConversationAggregate;
import cn.xiaofuge.domain.im.model.entity.ConversationEntity;
import cn.xiaofuge.domain.im.model.entity.ConversationMemberEntity;
import cn.xiaofuge.domain.im.model.entity.FriendEntity;
import cn.xiaofuge.domain.im.model.valobj.ConversationTypeEnumVO;
import cn.xiaofuge.domain.im.model.valobj.FriendStatusEnumVO;
import cn.xiaofuge.domain.im.model.valobj.MemberIdVO;
import cn.xiaofuge.domain.im.model.valobj.MemberRoleEnumVO;
import cn.xiaofuge.domain.im.model.valobj.MemberTypeEnumVO;
import cn.xiaofuge.domain.im.service.IImConversationService;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * IM 会话领域服务实现（对话即房间）
 * <p>
 * 存在性不泄露：会话不存在与非成员统一抛 IM_CONVERSATION_NOT_EXIST（对齐工程多用户隔离规范）。
 */
@Slf4j
@Service
public class ImConversationService implements IImConversationService {

    @Resource
    private IImConversationRepository imConversationRepository;
    @Resource
    private IImFriendRepository imFriendRepository;

    @Override
    public ConversationEntity createSingle(String userId, String targetUserId) {
        if (userId.equals(targetUserId)) {
            throw new AppException(ResponseCode.IM_FRIEND_SELF.getCode(), ResponseCode.IM_FRIEND_SELF.getInfo());
        }
        // 单聊限定好友（任一方向已同意即可）
        FriendEntity forward = imFriendRepository.queryFriend(userId, targetUserId);
        FriendEntity reverse = imFriendRepository.queryFriend(targetUserId, userId);
        boolean isFriend = (null != forward && FriendStatusEnumVO.ACCEPTED == forward.getStatus())
                || (null != reverse && FriendStatusEnumVO.ACCEPTED == reverse.getStatus());
        if (!isFriend) {
            throw new AppException(ResponseCode.IM_FRIEND_NOT_EXIST.getCode(), ResponseCode.IM_FRIEND_NOT_EXIST.getInfo());
        }
        // pairKey 去重：重复创建返回既有会话
        String pairKey = pairKey(userId, targetUserId);
        ConversationEntity exists = imConversationRepository.queryByPairKey(pairKey);
        if (null != exists) {
            return exists;
        }
        ConversationEntity conversation = ConversationEntity.builder()
                .conversationId(newConversationId())
                .type(ConversationTypeEnumVO.SINGLE)
                .ownerId(userId)
                .pairKey(pairKey)
                .createTime(new Date())
                .build();
        imConversationRepository.insertConversation(conversation);
        imConversationRepository.insertMember(member(conversation.getConversationId(), userId, MemberTypeEnumVO.USER, MemberRoleEnumVO.OWNER));
        imConversationRepository.insertMember(member(conversation.getConversationId(), targetUserId, MemberTypeEnumVO.USER, MemberRoleEnumVO.MEMBER));
        log.info("单聊已创建. conversationId={} userId={} targetUserId={}", conversation.getConversationId(), userId, targetUserId);
        return conversation;
    }

    @Override
    public ConversationEntity createGroup(String userId, String name, List<String> memberUserIds) {
        ConversationEntity conversation = ConversationEntity.builder()
                .conversationId(newConversationId())
                .type(ConversationTypeEnumVO.GROUP)
                .name(name)
                .ownerId(userId)
                .createTime(new Date())
                .build();
        imConversationRepository.insertConversation(conversation);
        imConversationRepository.insertMember(member(conversation.getConversationId(), userId, MemberTypeEnumVO.USER, MemberRoleEnumVO.OWNER));
        // 邀请初始成员（去重，排除创建者）
        Set<String> invitees = new LinkedHashSet<>(null == memberUserIds ? List.of() : memberUserIds);
        invitees.remove(userId);
        for (String invitee : invitees) {
            imConversationRepository.insertMember(member(conversation.getConversationId(), invitee, MemberTypeEnumVO.USER, MemberRoleEnumVO.MEMBER));
        }
        log.info("群聊已创建. conversationId={} userId={} members={}", conversation.getConversationId(), userId, invitees.size() + 1);
        return conversation;
    }

    @Override
    public ConversationEntity createAgent(String userId, String name) {
        ConversationEntity conversation = ConversationEntity.builder()
                .conversationId(newConversationId())
                .type(ConversationTypeEnumVO.AGENT)
                .name(name)
                .ownerId(userId)
                .createTime(new Date())
                .build();
        imConversationRepository.insertConversation(conversation);
        imConversationRepository.insertMember(member(conversation.getConversationId(), userId, MemberTypeEnumVO.USER, MemberRoleEnumVO.OWNER));
        log.info("Agent 会话已创建. conversationId={} userId={}", conversation.getConversationId(), userId);
        return conversation;
    }

    @Override
    public void inviteMembers(String conversationId, String operatorUserId, List<MemberIdVO> invitees) {
        // 微信群语义：任意在群成员均可邀请好友加入；操作者不在群则 IM_NOT_MEMBER
        requireMemberConversation(conversationId, MemberIdVO.builder().id(operatorUserId).type(MemberTypeEnumVO.USER).build());
        for (MemberIdVO invitee : invitees) {
            ConversationMemberEntity exists = imConversationRepository.queryMember(
                    conversationId, invitee.getId(), invitee.getType());
            if (null != exists) {
                throw new AppException(ResponseCode.IM_MEMBER_EXISTS.getCode(), ResponseCode.IM_MEMBER_EXISTS.getInfo());
            }
            imConversationRepository.insertMember(member(conversationId, invitee.getId(), invitee.getType(), MemberRoleEnumVO.MEMBER));
            log.info("成员已加入会话. conversationId={} member={}", conversationId, invitee.routeKey());
        }
    }

    @Override
    public ConversationEntity renameGroup(String conversationId, String operatorUserId, String newName) {
        // 微信群语义：群主/管理员可修改群聊名称
        ConversationEntity conversation = requireManagerConversation(conversationId, operatorUserId);
        String name = null == newName ? "" : newName.trim();
        if (name.isEmpty() || name.length() > 32) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "群名称需 1-32 个字符");
        }
        imConversationRepository.updateName(conversationId, name);
        log.info("群聊已改名. conversationId={} operator={} newName={}", conversationId, operatorUserId, name);
        return ConversationEntity.builder()
                .conversationId(conversation.getConversationId())
                .type(conversation.getType())
                .name(name)
                .ownerId(conversation.getOwnerId())
                .pairKey(conversation.getPairKey())
                .createTime(conversation.getCreateTime())
                .build();
    }

    @Override
    public ConversationAggregate queryAggregate(String conversationId) {
        ConversationEntity conversation = imConversationRepository.queryConversation(conversationId);
        if (null == conversation) {
            return null;
        }
        return ConversationAggregate.builder()
                .conversation(conversation)
                .members(imConversationRepository.queryMembers(conversationId))
                .build();
    }

    @Override
    public List<ConversationEntity> listMine(String userId) {
        return imConversationRepository.queryConversationsOfUser(userId);
    }

    @Override
    public List<ConversationMemberEntity> listMembers(String conversationId) {
        return imConversationRepository.queryMembers(conversationId);
    }

    @Override
    public ConversationEntity requireMemberConversation(String conversationId, MemberIdVO member) {
        ConversationEntity conversation = imConversationRepository.queryConversation(conversationId);
        if (null == conversation) {
            // 不泄露会话存在性
            throw new AppException(ResponseCode.IM_CONVERSATION_NOT_EXIST.getCode(), ResponseCode.IM_CONVERSATION_NOT_EXIST.getInfo());
        }
        ConversationMemberEntity memberEntity = imConversationRepository.queryMember(
                conversationId, member.getId(), member.getType());
        if (null == memberEntity) {
            throw new AppException(ResponseCode.IM_NOT_MEMBER.getCode(), ResponseCode.IM_NOT_MEMBER.getInfo());
        }
        return conversation;
    }

    @Override
    public ConversationEntity requireManagerConversation(String conversationId, String operatorUserId) {
        ConversationEntity conversation = requireMemberConversation(conversationId,
                MemberIdVO.builder().id(operatorUserId).type(MemberTypeEnumVO.USER).build());
        ConversationMemberEntity memberEntity = imConversationRepository.queryMember(
                conversationId, operatorUserId, MemberTypeEnumVO.USER);
        if (null == memberEntity || !memberEntity.getRole().canManage()) {
            throw new AppException(ResponseCode.IM_FORBIDDEN.getCode(), ResponseCode.IM_FORBIDDEN.getInfo());
        }
        return conversation;
    }

    private String pairKey(String userId, String targetUserId) {
        // 有序对去重：无方向性
        return userId.compareTo(targetUserId) < 0
                ? userId + "_" + targetUserId
                : targetUserId + "_" + userId;
    }

    private ConversationMemberEntity member(String conversationId, String memberId,
                                            MemberTypeEnumVO type, MemberRoleEnumVO role) {
        return ConversationMemberEntity.builder()
                .conversationId(conversationId)
                .memberId(memberId)
                .memberType(type)
                .role(role)
                .build();
    }

    private String newConversationId() {
        return "conv_" + UUID.randomUUID().toString().replace("-", "");
    }

}
