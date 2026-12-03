package com.jianwei.feiyi.controller;

import com.jianwei.feiyi.common.ApiResponse;
import com.jianwei.feiyi.common.BusinessException;
import com.jianwei.feiyi.config.AuthSession;
import com.jianwei.feiyi.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// 认证接口：普通登录 / 管理员专用登录 / 注册 / 查询当前登录人 / 退出
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ApiResponse<AuthService.UserView> login(@Valid @RequestBody LoginRequest request, HttpServletRequest servletRequest) {
        // 普通登录不限制角色，校验密码后把用户写进 Session
        return loginInternal(request, false, servletRequest);
    }

    @PostMapping("/admin-login")
    public ApiResponse<AuthService.UserView> adminLogin(@Valid @RequestBody LoginRequest request, HttpServletRequest servletRequest) {
        // 管理后台入口：adminOnly=true，非管理员账号会直接被拒绝
        return loginInternal(request, true, servletRequest);
    }

    @PostMapping("/register")
    public ApiResponse<AuthService.UserView> register(@Valid @RequestBody RegisterRequest request, HttpServletRequest servletRequest) {
        // 注册成功后直接建立会话，前端无需再登录一次
        AuthService.UserView user = authService.register(request.username(), request.email(), request.password());
        setSession(servletRequest, user);
        return ApiResponse.ok(user);
    }

    @GetMapping("/me")
    public ApiResponse<AuthService.UserView> me(HttpSession session) {
        // 前端刷新页面时用它恢复登录态；未登录返回 data=null 而不是报错
        AuthSession.SessionUser user = session.getAttribute(AuthSession.LOGIN_USER) == null
                ? null
                : (AuthSession.SessionUser) session.getAttribute(AuthSession.LOGIN_USER);
        return ApiResponse.ok(user == null ? null : authService.getProfile(user.id()));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request) {
        // 销毁 Session，服务端不再保留任何登录凭证
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ApiResponse.ok();
    }

    private ApiResponse<AuthService.UserView> loginInternal(
            LoginRequest request,
            boolean adminOnly,
            HttpServletRequest servletRequest
    ) {
        AuthService.UserView user = authService.login(request.email(), request.password(), adminOnly);
        setSession(servletRequest, user);
        return ApiResponse.ok(user);
    }

    private void setSession(HttpServletRequest request, AuthService.UserView user) {
        // 先废弃旧 Session 再新建，防止 Session 固定攻击（登录前后复用同一会话 ID）
        HttpSession oldSession = request.getSession(false);
        if (oldSession != null) {
            oldSession.invalidate();
        }
        HttpSession session = request.getSession(true);
        session.setAttribute(
                AuthSession.LOGIN_USER,
                new AuthSession.SessionUser(user.id(), user.username(), user.role())
        );
    }

    public record LoginRequest(
            @NotBlank(message = "请输入邮箱")
            @Email(message = "请输入有效邮箱")
            String email,

            @NotBlank(message = "请输入密码")
            String password
    ) {
    }

    public record RegisterRequest(
            @NotBlank(message = "请输入昵称")
            @Size(min = 2, max = 40, message = "昵称长度需要 2 至 40 个字符")
            String username,

            @NotBlank(message = "请输入邮箱")
            @Email(message = "请输入有效邮箱")
            String email,

            @NotBlank(message = "请输入密码")
            @Size(min = 8, max = 72, message = "密码至少 8 位")
            @Pattern(
                    regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$",
                    message = "密码需要同时包含字母和数字"
            )
            String password
    ) {
    }
}
