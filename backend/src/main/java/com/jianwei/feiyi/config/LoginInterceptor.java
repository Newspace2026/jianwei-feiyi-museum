package com.jianwei.feiyi.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jianwei.feiyi.common.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

@Component
@RequiredArgsConstructor
public class LoginInterceptor implements HandlerInterceptor {

    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 浏览器跨域预检请求直接放行，否则前端拿不到 Access-Control 响应头
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        // 从 HttpSession 取登录用户（登录成功时由 AuthController 写入 LOGIN_USER）
        Object currentUser = request.getSession(false) == null
                ? null
                : request.getSession(false).getAttribute(AuthSession.LOGIN_USER);
        if (currentUser == null) {
            writeError(response, 401, "请先登录后再操作");
            return false;
        }

        // 第二层判断：/api/admin/** 还要求角色为 ADMIN，普通用户访问返回 403
        if (request.getRequestURI().startsWith("/api/admin/")) {
            AuthSession.SessionUser user = (AuthSession.SessionUser) currentUser;
            if (!"ADMIN".equals(user.role())) {
                writeError(response, 403, "需要管理员权限");
                return false;
            }
        }
        return true;
    }

    private void writeError(HttpServletResponse response, int code, String message) throws Exception {
        // 直接写 JSON 响应，保证拦截后前端仍然拿到统一格式 { code, message }
        response.setStatus(code);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), ApiResponse.error(code, message));
    }
}
