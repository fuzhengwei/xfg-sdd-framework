package cn.xiaofuge.config;

import cn.xiaofuge.trigger.http.AuthTokenInterceptor;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 认证拦截器注册配置
 * <p>
 * 拦截 /api/v1/** 全部业务接口，放行认证公开接口（注册/登录/发码/刷新）；
 * agent 域接口由此纳入真实用户身份（AuthContext 替代前端直传 userId）。
 */
@Configuration
public class AuthTokenInterceptorConfig implements WebMvcConfigurer {

    /** 认证公开接口（匿名可访问） */
    private static final String[] AUTH_WHITELIST = {
            "/api/v1/auth/register",
            "/api/v1/auth/login",
            "/api/v1/auth/sms/send-code",
            "/api/v1/auth/refresh-token",
            "/api/v1/auth/social-auth-url"
    };

    @Resource
    private AuthTokenInterceptor authTokenInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authTokenInterceptor)
                .addPathPatterns("/api/v1/**")
                .excludePathPatterns(AUTH_WHITELIST);
    }

}
