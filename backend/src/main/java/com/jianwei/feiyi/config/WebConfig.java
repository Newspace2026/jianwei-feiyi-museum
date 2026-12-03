package com.jianwei.feiyi.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final LoginInterceptor loginInterceptor;
    private final AdminAuditInterceptor adminAuditInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 只拦截“需要登录”的接口：后台、收藏、评论、预约、个人中心、AI 历史、答题交卷、成长与消息、心愿写入
        registry.addInterceptor(loginInterceptor)
                .addPathPatterns(
                        "/api/admin/**",
                        "/api/favorites/**",
                        "/api/signups/**",
                        "/api/profile/**",
                        "/api/growth/**",
                        "/api/messages/**",
                        "/api/chat/history",
                        "/api/quiz/submit",
                        "/api/comments/**"
                );
        // 审计拦截器放在后面，保证只有通过登录校验的请求才会被记录
        registry.addInterceptor(adminAuditInterceptor)
                .addPathPatterns("/api/admin/**");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        // 前后端分离开发时跨域：放行 Vite（5173）与演示服务器（5180），允许携带 Session Cookie
        registry.addMapping("/api/**")
                .allowedOrigins(
                        "http://localhost:5173",
                        "http://127.0.0.1:5173",
                        "http://localhost:5180",
                        "http://127.0.0.1:5180",
                        "http://localhost:5181",
                        "http://127.0.0.1:5181"
                )
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }
}
