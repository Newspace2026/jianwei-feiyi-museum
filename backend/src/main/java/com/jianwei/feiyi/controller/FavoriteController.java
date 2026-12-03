package com.jianwei.feiyi.controller;

import com.jianwei.feiyi.common.ApiResponse;
import com.jianwei.feiyi.config.AuthSession;
import com.jianwei.feiyi.mapper.FavoriteMapper;
import com.jianwei.feiyi.service.HeritageService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

// 收藏接口：需登录（由 WebConfig 中拦截器保证），用一个 toggle 接口同时完成“收藏/取消收藏”
@RestController
@RequestMapping("/api/favorites")
@RequiredArgsConstructor
public class FavoriteController {

    private final FavoriteMapper favoriteMapper;
    private final com.jianwei.feiyi.service.GrowthService growthService;

    @GetMapping
    public ApiResponse<List<HeritageService.HeritageView>> list(HttpSession session) {
        Long userId = currentUserId(session);
        List<HeritageService.HeritageView> items = favoriteMapper.findByUser(userId).stream()
                .map(HeritageService.HeritageView::from)
                .toList();
        return ApiResponse.ok(items);
    }

    @PostMapping("/{heritageId}/toggle")
    @Transactional
    public ApiResponse<Map<String, Object>> toggle(@PathVariable Long heritageId, HttpSession session) {
        // 先查是否已收藏：有则删除，无则新增，再返回最新状态给前端切换图标
        Long userId = currentUserId(session);
        boolean favorited = favoriteMapper.exists(userId, heritageId) > 0;
        if (favorited) {
            favoriteMapper.delete(userId, heritageId);
        } else {
            favoriteMapper.insert(userId, heritageId);
            growthService.award(userId, "favorite", 2, "收藏了一项非遗");
        }
        return ApiResponse.ok(Map.of("favorited", !favorited));
    }

    private Long currentUserId(HttpSession session) {
        return ((AuthSession.SessionUser) session.getAttribute(AuthSession.LOGIN_USER)).id();
    }
}
