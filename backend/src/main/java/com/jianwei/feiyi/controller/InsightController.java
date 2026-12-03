package com.jianwei.feiyi.controller;

import com.jianwei.feiyi.common.ApiResponse;
import com.jianwei.feiyi.common.BusinessException;
import com.jianwei.feiyi.config.AuthSession;
import com.jianwei.feiyi.service.InsightService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

// 文化探索与数据洞察：非遗地图、历史时间轴、搜索联想、年度报告与后台大屏
@RestController
@RequiredArgsConstructor
public class InsightController {

    private final InsightService insightService;

    @GetMapping("/api/insight/map")
    public ApiResponse<Map<String, Object>> map() {
        return ApiResponse.ok(insightService.map());
    }

    @GetMapping("/api/insight/timeline")
    public ApiResponse<List<Map<String, Object>>> timeline() {
        return ApiResponse.ok(insightService.timeline());
    }

    @GetMapping("/api/insight/hot")
    public ApiResponse<List<Map<String, Object>>> hot() {
        return ApiResponse.ok(insightService.hot());
    }

    // 搜索框的“热搜 + 我的历史 + 输入联想”一次取回
    @GetMapping("/api/insight/search-assist")
    public ApiResponse<Map<String, Object>> searchAssist(@RequestParam(required = false) String q,
                                                         HttpServletRequest request) {
        Object current = request.getSession(false) == null
                ? null : request.getSession(false).getAttribute(AuthSession.LOGIN_USER);
        return ApiResponse.ok(insightService.searchAssist(
                current == null ? null : ((AuthSession.SessionUser) current).id(), q));
    }

    @GetMapping("/api/insight/report")
    public ApiResponse<Map<String, Object>> report(HttpSession session) {
        Object current = session.getAttribute(AuthSession.LOGIN_USER);
        if (current == null) {
            throw new BusinessException(401, "登录后查看你的年度观展报告");
        }
        return ApiResponse.ok(insightService.report(((AuthSession.SessionUser) current).id()));
    }

    @GetMapping("/api/admin/dashboard")
    public ApiResponse<Map<String, Object>> dashboard() {
        return ApiResponse.ok(insightService.dashboard());
    }
}
