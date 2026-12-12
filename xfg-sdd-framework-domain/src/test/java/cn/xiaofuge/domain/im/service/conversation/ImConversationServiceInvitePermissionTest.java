package cn.xiaofuge.domain.im.service.conversation;

import cn.xiaofuge.domain.im.adapter.repository.IImConversationRepository;
import cn.xiaofuge.domain.im.adapter.repository.IImFriendRepository;
import cn.xiaofuge.domain.im.model.entity.ConversationEntity;
import cn.xiaofuge.domain.im.model.entity.ConversationMemberEntity;
import cn.xiaofuge.domain.im.model.valobj.MemberIdVO;
import cn.xiaofuge.domain.im.model.valobj.MemberRoleEnumVO;
import cn.xiaofuge.domain.im.model.valobj.MemberTypeEnumVO;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 邀请成员权限单测（纯领域，不依赖 Spring）
 * <p>
 * 核心约定（微信群语义）：会话内任意成员（OWNER/ADMIN/MEMBER）均可邀请好友加入；
 * 非成员与不存在的会话按存在性不泄露规范处理。
 */
@ExtendWith(MockitoExtension.class)
class ImConversationServiceInvitePermissionTest {

    private static final String CONV = "conv_invite_001";
    private static final String OWNER_ID = "user_owner";
    private static final String MEMBER_ID = "user_member";
    private static final String OUTSIDER_ID = "user_outsider";
    private static final String INVITEE_ID = "user_invitee";

    @Mock
    private IImConversationRepository imConversationRepository;

    @Mock
    private IImFriendRepository imFriendRepository;

    private ImConversationService imConversationService;

    @BeforeEach
    void setUp() throws Exception {
        imConversationService = new ImConversationService();
        inject("imConversationRepository", imConversationRepository);
        inject("imFriendRepository", imFriendRepository);
    }

    private void inject(String fieldName, Object value) throws Exception {
        Field field = ImConversationService.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(imConversationService, value);
    }

    private void mockConversationExists() {
        when(imConversationRepository.queryConversation(CONV))
                .thenReturn(ConversationEntity.builder().conversationId(CONV).build());
    }

    private ConversationMemberEntity memberOf(String userId, MemberRoleEnumVO role) {
        return ConversationMemberEntity.builder()
                .conversationId(CONV)
                .memberId(userId)
                .memberType(MemberTypeEnumVO.USER)
                .role(role)
                .build();
    }

    @Test
    @DisplayName("MEMBER 角色也可以邀请好友加入（微信群语义）")
    void member_can_invite() {
        mockConversationExists();
        when(imConversationRepository.queryMember(CONV, MEMBER_ID, MemberTypeEnumVO.USER))
                .thenReturn(memberOf(MEMBER_ID, MemberRoleEnumVO.MEMBER));
        when(imConversationRepository.queryMember(CONV, INVITEE_ID, MemberTypeEnumVO.USER))
                .thenReturn(null);

        imConversationService.inviteMembers(CONV, MEMBER_ID,
                List.of(MemberIdVO.builder().id(INVITEE_ID).type(MemberTypeEnumVO.USER).build()));

        ArgumentCaptor<ConversationMemberEntity> captor = ArgumentCaptor.forClass(ConversationMemberEntity.class);
        verify(imConversationRepository).insertMember(captor.capture());
        assertEquals(INVITEE_ID, captor.getValue().getMemberId());
        assertEquals(MemberRoleEnumVO.MEMBER, captor.getValue().getRole());
    }

    @Test
    @DisplayName("OWNER 邀请不受影响（回归）")
    void owner_can_invite() {
        mockConversationExists();
        when(imConversationRepository.queryMember(CONV, OWNER_ID, MemberTypeEnumVO.USER))
                .thenReturn(memberOf(OWNER_ID, MemberRoleEnumVO.OWNER));
        when(imConversationRepository.queryMember(CONV, INVITEE_ID, MemberTypeEnumVO.USER))
                .thenReturn(null);

        imConversationService.inviteMembers(CONV, OWNER_ID,
                List.of(MemberIdVO.builder().id(INVITEE_ID).type(MemberTypeEnumVO.USER).build()));

        verify(imConversationRepository).insertMember(any(ConversationMemberEntity.class));
    }

    @Test
    @DisplayName("非成员邀请被拒绝（IM_NOT_MEMBER），且不写入成员")
    void outsider_rejected() {
        mockConversationExists();
        when(imConversationRepository.queryMember(CONV, OUTSIDER_ID, MemberTypeEnumVO.USER))
                .thenReturn(null);

        AppException ex = assertThrows(AppException.class, () ->
                imConversationService.inviteMembers(CONV, OUTSIDER_ID,
                        List.of(MemberIdVO.builder().id(INVITEE_ID).type(MemberTypeEnumVO.USER).build())));

        assertEquals(ResponseCode.IM_NOT_MEMBER.getCode(), ex.getCode());
        verify(imConversationRepository, never()).insertMember(any(ConversationMemberEntity.class));
    }

    @Test
    @DisplayName("会话不存在按存在性不泄露处理（IM_CONVERSATION_NOT_EXIST）")
    void conversation_not_exist() {
        when(imConversationRepository.queryConversation(CONV)).thenReturn(null);

        AppException ex = assertThrows(AppException.class, () ->
                imConversationService.inviteMembers(CONV, MEMBER_ID,
                        List.of(MemberIdVO.builder().id(INVITEE_ID).type(MemberTypeEnumVO.USER).build())));

        assertEquals(ResponseCode.IM_CONVERSATION_NOT_EXIST.getCode(), ex.getCode());
        verify(imConversationRepository, never()).insertMember(any(ConversationMemberEntity.class));
    }

    @Test
    @DisplayName("绑定 Bot 仍要求 OWNER/ADMIN（管理权语义不变）")
    void bot_binding_still_requires_manager() {
        mockConversationExists();
        when(imConversationRepository.queryMember(eq(CONV), eq(MEMBER_ID), eq(MemberTypeEnumVO.USER)))
                .thenReturn(memberOf(MEMBER_ID, MemberRoleEnumVO.MEMBER));

        AppException ex = assertThrows(AppException.class, () ->
                imConversationService.requireManagerConversation(CONV, MEMBER_ID));

        assertEquals(ResponseCode.IM_FORBIDDEN.getCode(), ex.getCode());
    }

}
