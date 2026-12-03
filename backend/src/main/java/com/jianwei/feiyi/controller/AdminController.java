package com.jianwei.feiyi.controller;

import com.jianwei.feiyi.common.ApiResponse;
import com.jianwei.feiyi.config.AuthSession;
import com.jianwei.feiyi.dto.HeritageInput;
import com.jianwei.feiyi.entity.ChatLog;
import com.jianwei.feiyi.entity.HeritageItem;
import com.jianwei.feiyi.entity.UserAccount;
import com.jianwei.feiyi.service.AdminService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// 管理后台接口：/api/admin/** 统一由 LoginInterceptor 校验“已登录 + ADMIN 角色”
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/overview")
    public ApiResponse<AdminService.Overview> overview() {
        // 后台首页用一次请求拿到：统计数字 + 全部馆藏 + 用户 + 最近对话
        return ApiResponse.ok(adminService.overview());
    }

    @GetMapping("/heritage")
    public ApiResponse<List<HeritageItem>> heritage() {
        return ApiResponse.ok(adminService.listHeritage());
    }

    @PostMapping("/heritage")
    public ApiResponse<HeritageItem> createHeritage(@Valid @RequestBody HeritageInput input) {
        return ApiResponse.ok(adminService.createHeritage(input));
    }

    @PutMapping("/heritage/{id}")
    public ApiResponse<HeritageItem> updateHeritage(
            @PathVariable Long id,
            @Valid @RequestBody HeritageInput input
    ) {
        return ApiResponse.ok(adminService.updateHeritage(id, input));
    }

    @DeleteMapping("/heritage/{id}")
    public ApiResponse<Void> deleteHeritage(@PathVariable Long id) {
        adminService.deleteHeritage(id);
        return ApiResponse.ok();
    }

    @GetMapping("/users")
    public ApiResponse<List<UserAccount>> users() {
        List<UserAccount> users = adminService.listUsers();
        // 密码哈希属于敏感字段，返回给前端前统一清空
        users.forEach(user -> user.setPasswordHash(null));
        return ApiResponse.ok(users);
    }

    @PatchMapping("/users/{id}/status")
    public ApiResponse<Void> updateUserStatus(
            @PathVariable Long id,
            @RequestBody UserStatusRequest request,
            HttpSession session
    ) {
        AuthSession.SessionUser operator = (AuthSession.SessionUser) session.getAttribute(AuthSession.LOGIN_USER);
        adminService.setUserStatus(operator.id(), id, request.status());
        return ApiResponse.ok();
    }

    @GetMapping("/chats")
    public ApiResponse<List<ChatLog>> chats() {
        return ApiResponse.ok(adminService.listChats());
    }

    public record UserStatusRequest(Integer status) {
    }
}
