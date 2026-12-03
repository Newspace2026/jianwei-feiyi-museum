package com.jianwei.feiyi.controller;

import com.jianwei.feiyi.common.ApiResponse;
import com.jianwei.feiyi.config.AuthSession;
import com.jianwei.feiyi.dto.SignupView;
import com.jianwei.feiyi.service.SignupService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// 活动接口：活动列表公开（未登录也能看剩余席位），预约与取消需要登录
@RestController
@RequiredArgsConstructor
public class ActivityController {

    private final SignupService signupService;

    @GetMapping("/api/activities")
    public ApiResponse<List<SignupService.ActivityView>> list(HttpServletRequest request) {
        return ApiResponse.ok(signupService.activities(optionalUserId(request)));
    }

    @PostMapping("/api/signups/{activityId}")
    public ApiResponse<SignupService.ActivityView> signup(@PathVariable Long activityId, HttpSession session) {
        return ApiResponse.ok(signupService.signup(activityId, currentUserId(session)));
    }

    @DeleteMapping("/api/signups/{activityId}")
    public ApiResponse<SignupService.ActivityView> cancel(@PathVariable Long activityId, HttpSession session) {
        return ApiResponse.ok(signupService.cancel(activityId, currentUserId(session)));
    }

    @GetMapping("/api/profile/signups")
    public ApiResponse<List<SignupView>> mySignups(HttpSession session) {
        return ApiResponse.ok(signupService.mySignups(currentUserId(session)));
    }

    @GetMapping("/api/admin/signups")
    public ApiResponse<List<SignupView>> allSignups() {
        return ApiResponse.ok(signupService.allSignups());
    }

    // 我的入场核销码（个人中心展示）
    @GetMapping("/api/profile/codes")
    public ApiResponse<List<java.util.Map<String, Object>>> myCodes(HttpSession session) {
        return ApiResponse.ok(signupService.myCodes(currentUserId(session)));
    }

    @GetMapping("/api/admin/codes")
    public ApiResponse<List<java.util.Map<String, Object>>> allCodes() {
        return ApiResponse.ok(signupService.allCodes());
    }

    // 管理员现场核销
    @PostMapping("/api/admin/codes/verify")
    public ApiResponse<java.util.Map<String, Object>> verify(@org.springframework.web.bind.annotation.RequestBody
                                                             CodeRequest request) {
        return ApiResponse.ok(signupService.checkin(request.code()));
    }

    public record CodeRequest(String code) {
    }

    private Long optionalUserId(HttpServletRequest request) {
        Object current = request.getSession(false) == null
                ? null
                : request.getSession(false).getAttribute(AuthSession.LOGIN_USER);
        return current == null ? null : ((AuthSession.SessionUser) current).id();
    }

    private Long currentUserId(HttpSession session) {
        return ((AuthSession.SessionUser) session.getAttribute(AuthSession.LOGIN_USER)).id();
    }
}
