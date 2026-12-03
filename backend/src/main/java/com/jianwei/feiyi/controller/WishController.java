package com.jianwei.feiyi.controller;

import com.jianwei.feiyi.common.ApiResponse;
import com.jianwei.feiyi.config.AuthSession;
import com.jianwei.feiyi.service.WishService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

// 心愿墙：观众许愿 → 管理员审核 → 前台展示与附议
@RestController
@RequiredArgsConstructor
public class WishController {

    private final WishService wishService;

    @GetMapping("/api/wishes")
    public ApiResponse<List<Map<String, Object>>> published() {
        return ApiResponse.ok(wishService.published());
    }

    @PostMapping("/api/wishes")
    public ApiResponse<Void> create(@Valid @RequestBody WishRequest request, HttpSession session) {
        AuthSession.SessionUser user = current(session);
        wishService.create(user.id(), user.username(), request.title(), request.region(), request.reason());
        return ApiResponse.ok();
    }

    @PostMapping("/api/wishes/{id}/support")
    public ApiResponse<Map<String, Object>> support(@PathVariable Long id, HttpSession session) {
        int count = wishService.support(id, current(session).id());
        return ApiResponse.ok(Map.of("supportCount", count));
    }

    @GetMapping("/api/admin/wishes")
    public ApiResponse<List<Map<String, Object>>> all() {
        return ApiResponse.ok(wishService.all());
    }

    @PatchMapping("/api/admin/wishes/{id}/status")
    public ApiResponse<Void> review(@PathVariable Long id, @RequestBody StatusRequest request) {
        wishService.review(id, request.status());
        return ApiResponse.ok();
    }

    private AuthSession.SessionUser current(HttpSession session) {
        Object value = session.getAttribute(AuthSession.LOGIN_USER);
        // 心愿列表公开可看，写入与附议必须登录；这里手动校验，避免拦截器把 GET 也挡掉
        if (value == null) {
            throw new com.jianwei.feiyi.common.BusinessException(401, "请先登录后再许愿");
        }
        return (AuthSession.SessionUser) value;
    }

    public record WishRequest(@NotBlank(message = "请填写项目名称")
                              @Size(max = 80, message = "项目名称最多 80 字") String title,
                              String region,
                              @Size(max = 300, message = "理由最多 300 字") String reason) {
    }

    public record StatusRequest(Integer status) {
    }
}
