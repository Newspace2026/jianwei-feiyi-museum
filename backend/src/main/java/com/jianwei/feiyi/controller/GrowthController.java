package com.jianwei.feiyi.controller;

import com.jianwei.feiyi.common.ApiResponse;
import com.jianwei.feiyi.config.AuthSession;
import com.jianwei.feiyi.mapper.MessageMapper;
import com.jianwei.feiyi.service.GrowthService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

// 成长中心：签到积分、徽章墙与站内消息，全部需要登录
@RestController
@RequiredArgsConstructor
public class GrowthController {

    private final GrowthService growthService;
    private final MessageMapper messageMapper;

    @GetMapping("/api/growth/summary")
    public ApiResponse<Map<String, Object>> summary(HttpSession session) {
        return ApiResponse.ok(growthService.summary(userId(session)));
    }

    @PostMapping("/api/growth/checkin")
    public ApiResponse<Map<String, Object>> checkin(HttpSession session) {
        return ApiResponse.ok(growthService.checkin(userId(session)));
    }

    @GetMapping("/api/messages")
    public ApiResponse<Map<String, Object>> messages(HttpSession session) {
        Long id = userId(session);
        return ApiResponse.ok(Map.of(
                "list", messageMapper.findByUser(id),
                "unread", messageMapper.unreadCount(id)
        ));
    }

    @GetMapping("/api/messages/unread")
    public ApiResponse<Map<String, Object>> unread(HttpSession session) {
        return ApiResponse.ok(Map.of("unread", messageMapper.unreadCount(userId(session))));
    }

    @PostMapping("/api/messages/{id}/read")
    public ApiResponse<Void> read(@PathVariable Long id, HttpSession session) {
        messageMapper.markRead(id, userId(session));
        return ApiResponse.ok();
    }

    @PostMapping("/api/messages/read-all")
    public ApiResponse<Void> readAll(HttpSession session) {
        messageMapper.markAllRead(userId(session));
        return ApiResponse.ok();
    }

    private Long userId(HttpSession session) {
        return ((AuthSession.SessionUser) session.getAttribute(AuthSession.LOGIN_USER)).id();
    }
}
