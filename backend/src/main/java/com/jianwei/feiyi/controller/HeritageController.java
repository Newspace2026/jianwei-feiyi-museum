package com.jianwei.feiyi.controller;

import com.jianwei.feiyi.common.ApiResponse;
import com.jianwei.feiyi.config.AuthSession;
import com.jianwei.feiyi.service.HeritageService;
import com.jianwei.feiyi.service.ProfileService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// 馆藏公开接口：列表支持“类别 + 关键词 + 是否精选”三种可选筛选组合
@RestController
@RequestMapping("/api/heritage")
@RequiredArgsConstructor
public class HeritageController {

    private final HeritageService heritageService;
    private final ProfileService profileService;
    private final com.jianwei.feiyi.service.GrowthService growthService;
    private final com.jianwei.feiyi.service.InsightService insightService;
    private final com.jianwei.feiyi.service.RatingService ratingService;

    @GetMapping
    public ApiResponse<List<HeritageService.HeritageView>> list(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Boolean featured,
            HttpServletRequest request
    ) {
        // Service 内部会做空串/“全部”归一化，并把实体转成前端需要的视图对象
        Object current = currentUser(request);
        insightService.recordSearch(current == null ? null : ((AuthSession.SessionUser) current).id(), q);
        return ApiResponse.ok(heritageService.search(category, q, featured));
    }

    @GetMapping("/{id}")
    public ApiResponse<HeritageService.HeritageView> detail(@PathVariable Long id, HttpServletRequest request) {
        // 详情接口顺带累加一次浏览量，并校验项目是否已下架
        HeritageService.HeritageView view = heritageService.detail(id);
        // 已登录用户再看详情时记一条浏览足迹，用于个人中心的“最近浏览”
        Object current = currentUser(request);
        if (current != null) {
            Long userId = ((AuthSession.SessionUser) current).id();
            profileService.recordView(userId, id);
            growthService.award(userId, "view", 1, "浏览「" + view.title() + "」");
        }
        return ApiResponse.ok(view);
    }

    // 档案评分：读取公开，打分需登录
    @GetMapping("/{id}/rating")
    public ApiResponse<java.util.Map<String, Object>> rating(@PathVariable Long id, HttpServletRequest request) {
        Object current = currentUser(request);
        return ApiResponse.ok(ratingService.summary(id, current == null ? null : ((AuthSession.SessionUser) current).id()));
    }

    @org.springframework.web.bind.annotation.PostMapping("/{id}/rating")
    public ApiResponse<java.util.Map<String, Object>> rate(
            @PathVariable Long id,
            @org.springframework.web.bind.annotation.RequestBody RatingRequest body,
            HttpServletRequest request
    ) {
        AuthSession.SessionUser user = (AuthSession.SessionUser) currentUser(request);
        if (user == null) {
            throw new com.jianwei.feiyi.common.BusinessException(401, "登录后才能评分");
        }
        return ApiResponse.ok(ratingService.rate(id, user.id(), body.score()));
    }

    private Object currentUser(HttpServletRequest request) {
        return request.getSession(false) == null ? null : request.getSession(false).getAttribute(AuthSession.LOGIN_USER);
    }

    public record RatingRequest(Integer score) {
    }
}
