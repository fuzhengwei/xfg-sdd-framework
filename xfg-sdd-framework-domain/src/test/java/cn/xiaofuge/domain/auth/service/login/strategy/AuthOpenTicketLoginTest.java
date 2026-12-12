package cn.xiaofuge.domain.auth.service.login.strategy;

import cn.xiaofuge.domain.auth.adapter.repository.IAuthLogRepository;
import cn.xiaofuge.domain.auth.adapter.repository.IAuthTokenRepository;
import cn.xiaofuge.domain.auth.adapter.repository.IUserRepository;
import cn.xiaofuge.domain.auth.model.aggregate.UserAggregate;
import cn.xiaofuge.domain.auth.model.entity.LoginCommandEntity;
import cn.xiaofuge.domain.auth.service.IAuthService;
import cn.xiaofuge.domain.auth.service.login.AuthService;
import cn.xiaofuge.domain.auth.service.login.factory.LoginStrategyFactory;
import cn.xiaofuge.types.exception.AppException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 开放平台联合登录单测（纯领域，不依赖 Spring）
 * <p>
 * 覆盖契约：预置账号幂等（已存在复用不重建）、票据一次性消费（重放拒绝）、
 * 票据绑定用户装载、自动注册密码随机（票据登录无密码凭据）。
 */
@ExtendWith(MockitoExtension.class)
class AuthOpenTicketLoginTest {

    private static final String TICKET = "t-abc-123";
    private static final String USER_ID = "u0001test00";

    @Mock
    private IUserRepository userRepository;

    @Mock
    private IAuthTokenRepository authTokenRepository;

    @Mock
    private IAuthLogRepository authLogRepository;

    private IAuthService authService;
    private TicketLoginStrategy ticketStrategy;

    @BeforeEach
    void setUp() throws Exception {
        // AuthService 仅用到 userRepository / authTokenRepository（其余依赖不被本路径触碰）
        AuthService authServiceImpl = new AuthService(new LoginStrategyFactory(List.of()));
        inject(authServiceImpl, "userRepository", userRepository);
        inject(authServiceImpl, "authTokenRepository", authTokenRepository);
        authService = authServiceImpl;

        ticketStrategy = new TicketLoginStrategy();
        inject(ticketStrategy, "userRepository", userRepository);
        inject(ticketStrategy, "authTokenRepository", authTokenRepository);
        inject(ticketStrategy, "authLogRepository", authLogRepository);
    }

    private void inject(Object target, String fieldName, Object value) throws Exception {
        Class<?> type = target.getClass();
        while (null != type) {
            try {
                Field field = type.getDeclaredField(fieldName);
                field.setAccessible(true);
                field.set(target, value);
                return;
            } catch (NoSuchFieldException e) {
                type = type.getSuperclass();
            }
        }
        throw new NoSuchFieldException(fieldName);
    }

    private UserAggregate existingUser() {
        return UserAggregate.builder()
                .userId(USER_ID)
                .username("dsh_member_1")
                .nickname("成员一")
                .build();
    }

    private LoginCommandEntity ticketCommand(String ticket) {
        return LoginCommandEntity.builder().loginType("ticket").ticket(ticket).ip("127.0.0.1").build();
    }

    @Test
    @DisplayName("预置账号：新用户自动注册并签发票据")
    void provision_newUser_registers() {
        when(userRepository.queryByUsername("dsh_member_1")).thenReturn(null);

        var result = authService.provisionLoginTicket("dsh_member_1", "成员一", null);

        // 注册走领域内生成的随机 userId；票据必须绑定该 userId
        org.mockito.ArgumentCaptor<cn.xiaofuge.domain.auth.model.aggregate.UserAggregate> captor =
                org.mockito.ArgumentCaptor.forClass(cn.xiaofuge.domain.auth.model.aggregate.UserAggregate.class);
        verify(userRepository).createUser(captor.capture());
        assertEquals(captor.getValue().getUserId(), result.getUserId());
        assertEquals("dsh_member_1", result.getUsername());
        assertTrue(result.getCreated());
        assertNotNull(result.getTicket());
        verify(authTokenRepository).saveLoginTicket(anyString(), eq(result.getUserId()), anyLong());
    }

    @Test
    @DisplayName("预置账号：已存在用户幂等复用，不重复注册")
    void provision_existingUser_reuses() {
        when(userRepository.queryByUsername("dsh_member_1")).thenReturn(existingUser());

        var result = authService.provisionLoginTicket("dsh_member_1", null, null);

        assertFalse(result.getCreated());
        assertEquals("成员一", result.getNickname());
        verify(userRepository, never()).createUser(any());
        verify(authTokenRepository).saveLoginTicket(anyString(), eq(USER_ID), anyLong());
    }

    @Test
    @DisplayName("票据登录：有效票据换用户成功")
    void ticketLogin_validTicket_success() throws Exception {
        when(authTokenRepository.queryLoginFailCount(anyString())).thenReturn(0L);
        when(authTokenRepository.consumeLoginTicket(TICKET)).thenReturn(USER_ID);
        when(userRepository.queryByUserId(USER_ID)).thenReturn(existingUser());

        UserAggregate user = ticketStrategy.verify(ticketCommand(TICKET));

        assertEquals(USER_ID, user.getUserId());
        // 一次性消费：读取即删除
        verify(authTokenRepository).consumeLoginTicket(TICKET);
    }

    @Test
    @DisplayName("票据登录：票据重放（已消费/过期）统一拒绝")
    void ticketLogin_replayedTicket_rejected() {
        when(authTokenRepository.queryLoginFailCount(anyString())).thenReturn(0L);
        when(authTokenRepository.consumeLoginTicket(TICKET)).thenReturn(null);

        assertThrows(AppException.class, () -> ticketStrategy.verify(ticketCommand(TICKET)));
    }

}
