package cn.xiaofuge.domain.im.service.conversation;

import cn.xiaofuge.domain.im.adapter.repository.IImConversationRepository;
import cn.xiaofuge.domain.im.adapter.repository.IImFriendRepository;
import cn.xiaofuge.domain.im.model.entity.ConversationEntity;
import cn.xiaofuge.domain.im.model.entity.ConversationMemberEntity;
import cn.xiaofuge.domain.im.model.valobj.ConversationTypeEnumVO;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 群聊改名权限单测（纯领域，不依赖 Spring）
 * <p>
 * 核心约定（微信群语义）：群主/管理员可修改群名称；普通成员与非法名称被拒绝。
 */
@ExtendWith(MockitoExtension.class)
class ImConversationServiceRenameGroupTest {

    private static final String CONV = "conv_rename_001";
    private static final String OWNER_ID = "user_owner";
    private static final String MEMBER_ID = "user_member";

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

    private void mockConversation() {
        when(imConversationRepository.queryConversation(CONV))
                .thenReturn(ConversationEntity.builder()
                        .conversationId(CONV)
                        .type(ConversationTypeEnumVO.GROUP)
                        .name("旧群名")
                        .ownerId(OWNER_ID)
                        .build());
    }

    private void mockOperatorRole(String operatorId, MemberRoleEnumVO role) {
        when(imConversationRepository.queryMember(CONV, operatorId, MemberTypeEnumVO.USER))
                .thenReturn(ConversationMemberEntity.builder()
                        .conversationId(CONV)
                        .memberId(operatorId)
                        .memberType(MemberTypeEnumVO.USER)
                        .role(role)
                        .build());
    }

    @Test
    @DisplayName("群主可以修改群名称，名称被 trim 后落库")
    void owner_renames_group() {
        mockConversation();
        mockOperatorRole(OWNER_ID, MemberRoleEnumVO.OWNER);

        ConversationEntity updated = imConversationService.renameGroup(CONV, OWNER_ID, "  新群名  ");

        assertEquals("新群名", updated.getName());
        ArgumentCaptor<String> nameCaptor = ArgumentCaptor.forClass(String.class);
        verify(imConversationRepository).updateName(anyString(), nameCaptor.capture());
        assertEquals("新群名", nameCaptor.getValue());
    }

    @Test
    @DisplayName("管理员可以修改群名称")
    void admin_renames_group() {
        mockConversation();
        mockOperatorRole(MEMBER_ID, MemberRoleEnumVO.ADMIN);

        ConversationEntity updated = imConversationService.renameGroup(CONV, MEMBER_ID, "管理员改的名");

        assertEquals("管理员改的名", updated.getName());
        verify(imConversationRepository).updateName(CONV, "管理员改的名");
    }

    @Test
    @DisplayName("普通成员修改被拒绝（IM_FORBIDDEN），不落库")
    void member_rejected() {
        mockConversation();
        mockOperatorRole(MEMBER_ID, MemberRoleEnumVO.MEMBER);

        AppException ex = assertThrows(AppException.class, () ->
                imConversationService.renameGroup(CONV, MEMBER_ID, "随便改"));

        assertEquals(ResponseCode.IM_FORBIDDEN.getCode(), ex.getCode());
        verify(imConversationRepository, never()).updateName(anyString(), anyString());
    }

    @Test
    @DisplayName("空名称与超长名称被拒绝（ILLEGAL_PARAMETER）")
    void illegal_name_rejected() {
        mockConversation();
        mockOperatorRole(OWNER_ID, MemberRoleEnumVO.OWNER);

        AppException empty = assertThrows(AppException.class, () ->
                imConversationService.renameGroup(CONV, OWNER_ID, "   "));
        assertEquals(ResponseCode.ILLEGAL_PARAMETER.getCode(), empty.getCode());

        AppException tooLong = assertThrows(AppException.class, () ->
                imConversationService.renameGroup(CONV, OWNER_ID, "名".repeat(33)));
        assertEquals(ResponseCode.ILLEGAL_PARAMETER.getCode(), tooLong.getCode());

        verify(imConversationRepository, never()).updateName(anyString(), anyString());
    }

}
