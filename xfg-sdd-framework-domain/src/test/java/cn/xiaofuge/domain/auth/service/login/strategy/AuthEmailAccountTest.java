package cn.xiaofuge.domain.auth.service.login.strategy;

import cn.xiaofuge.domain.auth.adapter.repository.IAuthLogRepository;
import cn.xiaofuge.domain.auth.adapter.repository.IAuthTokenRepository;
import cn.xiaofuge.domain.auth.adapter.repository.IUserRepository;
import cn.xiaofuge.domain.auth.model.aggregate.UserAggregate;
import cn.xiaofuge.domain.auth.model.entity.LoginCommandEntity;
import cn.xiaofuge.domain.auth.model.entity.RegisterCommandEntity;
import cn.xiaofuge.domain.auth.service.IAuthService;
import cn.xiaofuge.domain.auth.service.login.AuthService;
import cn.xiaofuge.domain.auth.service.login.factory.LoginStrategyFactory;
import cn.xiaofuge.types.enums.ResponseCode;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 邮箱账号体系单测（纯领域，不依赖 Spring）
 * <p>
 * 覆盖：邮箱验证码注册（成功/码错/占用/无邮箱兼容）、邮箱验证码登录
 * （成功一次性消费/码错/未注册）、登录态绑定邮箱（成功/被占用/幂等放行）。
 */
@ExtendWith(MockitoExtension.class)
class AuthEmailAccountTest {

    private static final String EMAIL = "dev@example.com";
    private static final String CODE = "123456";
    private static final String USER_ID = "u0001test00";

    @Mock
    private IUserRepository userRepository;

    @Mock
    private IAuthTokenRepository authTokenRepository;

    @Mock
    private IAuthLogRepository authLogRepository;

    private IAuthService authService;
    private EmailLoginStrategy emailStrategy;

    @BeforeEach
    void setUp() throws Exception {
        AuthService authServiceImpl = new AuthService(new LoginStrategyFactory(List.of()));
        inject(authServiceImpl, "userRepository", userRepository);
        inject(authServiceImpl, "authTokenRepository", authTokenRepository);
        authService = authServiceImpl;

        emailStrategy = new EmailLoginStrategy();
        inject(emailStrategy, "userRepository", userRepository);
        inject(emailStrategy, "authTokenRepository", authTokenRepository);
        inject(emailStrategy, "authLogRepository", authLogRepository);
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

    private UserAggregate user(String email) {
        return UserAggregate.builder().userId(USER_ID).username("dev01").email(email).build();
    }

    // ---------------- 邮箱验证码注册 ----------------

    @Test
    @DisplayName("注册：携邮箱+正确验证码 → 校验通过并落库邮箱")
    void register_withEmailCode() {
        when(userRepository.queryByUsername("dev01")).thenReturn(null);
        when(userRepository.queryByEmail(EMAIL)).thenReturn(null);
        when(authTokenRepository.queryEmailCode(EMAIL)).thenReturn(CODE);

        authService.register(RegisterCommandEntity.builder()
                .username("dev01").password("123456").email(EMAIL).emailCode(CODE).build());

        verify(userRepository).createUser(any());
        org.mockito.ArgumentCaptor<UserAggregate> captor = org.mockito.ArgumentCaptor.forClass(UserAggregate.class);
        verify(userRepository).createUser(captor.capture());
        assertEquals(EMAIL, captor.getValue().getEmail());
        verify(authTokenRepository).removeEmailCode(EMAIL);
    }

    @Test
    @DisplayName("注册：验证码错误 → 拒绝且不建号")
    void register_wrongCode_rejected() {
        when(userRepository.queryByUsername("dev01")).thenReturn(null);
        when(userRepository.queryByEmail(EMAIL)).thenReturn(null);
        when(authTokenRepository.queryEmailCode(EMAIL)).thenReturn("999999");

        AppException e = assertThrows(AppException.class, () ->
                authService.register(RegisterCommandEntity.builder()
                        .username("dev01").password("123456").email(EMAIL).emailCode(CODE).build()));
        assertEquals(ResponseCode.AUTH_EMAIL_CODE_ERROR.getCode(), e.getCode());
        verify(userRepository, never()).createUser(any());
    }

    @Test
    @DisplayName("注册：邮箱已被占用 → 拒绝")
    void register_emailTaken_rejected() {
        when(userRepository.queryByUsername("dev01")).thenReturn(null);
        when(userRepository.queryByEmail(EMAIL)).thenReturn(user(EMAIL));

        AppException e = assertThrows(AppException.class, () ->
                authService.register(RegisterCommandEntity.builder()
                        .username("dev01").password("123456").email(EMAIL).emailCode(CODE).build()));
        assertEquals(ResponseCode.AUTH_EMAIL_EXIST.getCode(), e.getCode());
        verify(userRepository, never()).createUser(any());
    }

    @Test
    @DisplayName("注册：不填邮箱 → 保持旧路径兼容，直接建号")
    void register_withoutEmail_compatible() {
        when(userRepository.queryByUsername("dev01")).thenReturn(null);
        when(userRepository.createUser(any())).thenReturn(USER_ID);

        String userId = authService.register(RegisterCommandEntity.builder()
                .username("dev01").password("123456").build());

        assertNotNull(userId);
        verify(userRepository, never()).queryByEmail(any());
        verify(authTokenRepository, never()).queryEmailCode(any());
    }

    // ---------------- 邮箱验证码登录 ----------------

    @Test
    @DisplayName("登录：邮箱+正确验证码 → 一次性消费后按邮箱定位用户")
    void login_success_consumesCode() {
        when(authTokenRepository.queryLoginFailCount(EMAIL)).thenReturn(0L);
        when(authTokenRepository.queryEmailCode(EMAIL)).thenReturn(CODE);
        when(userRepository.queryByEmail(EMAIL)).thenReturn(user(EMAIL));

        UserAggregate result = emailStrategy.verify(LoginCommandEntity.builder()
                .loginType("email_code").email(EMAIL).emailCode(CODE).build());

        assertEquals(USER_ID, result.getUserId());
        verify(authTokenRepository).removeEmailCode(EMAIL);
    }

    @Test
    @DisplayName("登录：验证码错误 → 拒绝且不消费")
    void login_wrongCode_rejected() {
        when(authTokenRepository.queryLoginFailCount(EMAIL)).thenReturn(0L);
        when(authTokenRepository.queryEmailCode(EMAIL)).thenReturn("999999");

        assertThrows(AppException.class, () -> emailStrategy.verify(LoginCommandEntity.builder()
                .loginType("email_code").email(EMAIL).emailCode(CODE).build()));
        verify(userRepository, never()).queryByEmail(any());
    }

    @Test
    @DisplayName("登录：邮箱未注册 → 明确提示先注册绑定")
    void login_emailNotRegistered_rejected() {
        when(authTokenRepository.queryLoginFailCount(EMAIL)).thenReturn(0L);
        when(authTokenRepository.queryEmailCode(EMAIL)).thenReturn(CODE);
        when(userRepository.queryByEmail(EMAIL)).thenReturn(null);

        AppException e = assertThrows(AppException.class, () -> emailStrategy.verify(LoginCommandEntity.builder()
                .loginType("email_code").email(EMAIL).emailCode(CODE).build()));
        assertTrue(e.getInfo().contains("未注册"));
    }

    // ---------------- 登录态绑定邮箱 ----------------

    @Test
    @DisplayName("绑定：GitHub 账号补绑邮箱 → 验证码消费后落库")
    void bindEmail_githubAccount() {
        when(userRepository.queryByEmail(EMAIL)).thenReturn(null);
        when(userRepository.queryByUserId(USER_ID)).thenReturn(user(null));
        when(authTokenRepository.queryEmailCode(EMAIL)).thenReturn(CODE);

        authService.bindEmail(USER_ID, EMAIL, CODE);

        verify(userRepository).updateEmail(USER_ID, EMAIL);
        verify(authTokenRepository).removeEmailCode(EMAIL);
    }

    @Test
    @DisplayName("绑定：邮箱被其他账号占用 → 拒绝")
    void bindEmail_takenByOther_rejected() {
        when(userRepository.queryByEmail(EMAIL)).thenReturn(user(EMAIL));

        AppException e = assertThrows(AppException.class, () ->
                authService.bindEmail("u0002other0", EMAIL, CODE));
        assertEquals(ResponseCode.AUTH_EMAIL_EXIST.getCode(), e.getCode());
        verify(userRepository, never()).updateEmail(any(), eq(EMAIL));
    }

    @Test
    @DisplayName("绑定：本人已绑同邮箱 → 幂等放行不重写")
    void bindEmail_sameEmail_idempotent() {
        when(userRepository.queryByEmail(EMAIL)).thenReturn(user(EMAIL));
        when(userRepository.queryByUserId(USER_ID)).thenReturn(user(EMAIL));

        authService.bindEmail(USER_ID, EMAIL, CODE);

        verify(userRepository, never()).updateEmail(any(), eq(EMAIL));
        verify(authTokenRepository, never()).queryEmailCode(any());
    }

}
