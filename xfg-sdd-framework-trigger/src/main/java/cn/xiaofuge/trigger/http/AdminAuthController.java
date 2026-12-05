package cn.xiaofuge.trigger.http;

import cn.xiaofuge.api.dto.AuthLoginRequestDTO;
import cn.xiaofuge.api.dto.AuthLoginResponseDTO;
import cn.xiaofuge.api.response.Response;
import cn.xiaofuge.domain.auth.model.entity.AdminUserEntity;
import cn.xiaofuge.domain.auth.service.AdminAuthService;
import cn.xiaofuge.types.enums.ResponseCode;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 管理端登录入站适配器（admin_user 表账号，与商城用户登录隔离）
 * <p>
 * admin-login 免登录（登录前置）；admin-me / admin-logout 由 AdminTokenInterceptor 校验管理会话。
 */
@Slf4j
@RestController
@CrossOrigin
@RequestMapping("/api/v1/auth")
public class AdminAuthController {

    @Resource
    private AdminAuthService adminAuthService;

    /**
     * 管理员登录（账号密码，数据库 admin_user 配置）
     * <p>
     * 调试：POST /api/v1/auth/admin-login {"username":"admin","password":"admin123"}
     */
    @PostMapping("/admin-login")
    public Response<AuthLoginResponseDTO> adminLogin(@RequestBody AuthLoginRequestDTO requestDTO) {
        try {
            AdminUserEntity admin = adminAuthService.login(requestDTO.getUsername(), requestDTO.getPassword());
            return Response.<AuthLoginResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(AuthLoginResponseDTO.builder()
                            .accessToken(admin.getToken())
                            .username(admin.getUsername())
                            .nickname(admin.getNickname())
                            .build())
                    .build();
        } catch (Exception e) {
            log.info("管理员登录失败. username={}", requestDTO.getUsername());
            return buildErrorResponse(e);
        }
    }

    /**
     * 当前管理会话信息（前端登录门恢复用）
     */
    @GetMapping("/admin-me")
    public Response<Map<String, String>> adminMe(HttpServletRequest request) {
        String username = (String) request.getAttribute(AdminTokenInterceptor.ATTR_ADMIN_USERNAME);
        return Response.<Map<String, String>>builder()
                .code(ResponseCode.SUCCESS.getCode())
                .info(ResponseCode.SUCCESS.getInfo())
                .data(Map.of("username", username == null ? "" : username))
                .build();
    }

    /**
     * 管理员登出（会话即时失效）
     */
    @PostMapping("/admin-logout")
    public Response<Boolean> adminLogout(HttpServletRequest request) {
        String token = adminAuthService.extractToken(request.getHeader("Authorization"));
        adminAuthService.logout(token);
        return Response.<Boolean>builder()
                .code(ResponseCode.SUCCESS.getCode())
                .info(ResponseCode.SUCCESS.getInfo())
                .data(Boolean.TRUE)
                .build();
    }

    private <T> Response<T> buildErrorResponse(Exception e) {
        if (e instanceof cn.xiaofuge.types.exception.AppException appException) {
            return Response.<T>builder()
                    .code(appException.getCode())
                    .info(appException.getInfo())
                    .build();
        }
        log.error("管理端登录接口异常", e);
        return Response.<T>builder()
                .code(ResponseCode.UN_ERROR.getCode())
                .info(ResponseCode.UN_ERROR.getInfo())
                .build();
    }

}
