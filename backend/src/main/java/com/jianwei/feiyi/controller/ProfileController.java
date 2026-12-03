package com.jianwei.feiyi.controller;

import com.jianwei.feiyi.common.ApiResponse;
import com.jianwei.feiyi.config.AuthSession;
import com.jianwei.feiyi.service.HeritageService;
import com.jianwei.feiyi.service.ProfileService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// 个人中心接口：资料统计、改昵称、改密码、最近浏览（全部要求登录）
@RestController
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping("/api/profile")
    public ApiResponse<ProfileService.ProfileView> profile(HttpSession session) {
        return ApiResponse.ok(profileService.profile(currentUserId(session)));
    }

    @PutMapping("/api/profile")
    public ApiResponse<ProfileService.ProfileView> updateProfile(@Valid @RequestBody UsernameRequest request,
                                                                HttpSession session) {
        ProfileService.ProfileView view = profileService.updateUsername(currentUserId(session), request.username());
        // 昵称同时写回 Session，避免页面右上角仍显示旧名字
        session.setAttribute(
                AuthSession.LOGIN_USER,
                new AuthSession.SessionUser(view.id(), view.username(), view.role())
        );
        return ApiResponse.ok(view);
    }

    @PutMapping("/api/profile/password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody PasswordRequest request, HttpSession session) {
        profileService.changePassword(currentUserId(session), request.oldPassword(), request.newPassword());
        return ApiResponse.ok();
    }

    @GetMapping("/api/profile/history")
    public ApiResponse<List<HeritageService.HeritageView>> history(HttpSession session) {
        return ApiResponse.ok(profileService.recentHistory(currentUserId(session)));
    }

    private Long currentUserId(HttpSession session) {
        return ((AuthSession.SessionUser) session.getAttribute(AuthSession.LOGIN_USER)).id();
    }

    public record UsernameRequest(@NotBlank(message = "请输入昵称") String username) {
    }

    public record PasswordRequest(@NotBlank(message = "请输入原密码") String oldPassword,
                                  @NotBlank(message = "请输入新密码") String newPassword) {
    }
}
