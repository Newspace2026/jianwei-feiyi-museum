package com.jianwei.feiyi.service;

import com.jianwei.feiyi.mapper.ActivityMapper;
import com.jianwei.feiyi.mapper.CheckinCodeMapper;
import com.jianwei.feiyi.mapper.CommentMapper;
import com.jianwei.feiyi.mapper.FavoriteMapper;
import com.jianwei.feiyi.mapper.GrowthMapper;
import com.jianwei.feiyi.mapper.HeritageMapper;
import com.jianwei.feiyi.mapper.InsightMapper;
import com.jianwei.feiyi.mapper.QuizMapper;
import com.jianwei.feiyi.mapper.RatingMapper;
import com.jianwei.feiyi.mapper.SignupMapper;
import com.jianwei.feiyi.mapper.UserMapper;
import com.jianwei.feiyi.mapper.WishMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// 数据洞察：非遗地图、历史时间轴、年度观展报告、后台数据大屏与搜索热词
@Service
@RequiredArgsConstructor
public class InsightService {

    private final InsightMapper insightMapper;
    private final HeritageMapper heritageMapper;
    private final UserMapper userMapper;
    private final ActivityMapper activityMapper;
    private final SignupMapper signupMapper;
    private final CommentMapper commentMapper;
    private final FavoriteMapper favoriteMapper;
    private final RatingMapper ratingMapper;
    private final QuizMapper quizMapper;
    private final GrowthMapper growthMapper;
    private final CheckinCodeMapper checkinCodeMapper;
    private final WishMapper wishMapper;

    public Map<String, Object> map() {
        // region 形如“江苏 · 苏州”，取前半段作为省份聚合，便于地图与列表展示
        Map<String, Integer> provinces = new LinkedHashMap<>();
        for (Map<String, Object> row : insightMapper.regionStats()) {
            String region = String.valueOf(row.get("region"));
            String province = region.contains("·") ? region.split("·")[0].trim() : region.trim();
            int count = Integer.parseInt(String.valueOf(row.get("count")));
            provinces.merge(province, count, Integer::sum);
        }
        return Map.of("regions", insightMapper.regionStats(), "provinces", provinces,
                "categories", insightMapper.categoryStats());
    }

    public List<Map<String, Object>> timeline() {
        return insightMapper.timeline();
    }

    public Map<String, Object> report(Long userId) {
        Map<String, Object> views = insightMapper.myViewSummary(userId);
        int viewCount = views == null || views.get("views") == null
                ? 0 : Integer.parseInt(String.valueOf(views.get("views")));
        String level = viewCount >= 30 ? "资深观展人" : viewCount >= 10 ? "常驻观众" : viewCount >= 1 ? "初入园访客" : "尚未启程";
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("level", level);
        data.put("firstDay", views == null ? null : views.get("firstDay"));
        data.put("lastDay", views == null ? null : views.get("lastDay"));
        data.put("views", viewCount);
        data.put("distinct", heritageMapper.findAll().isEmpty() ? 0 : viewCount);
        data.put("categories", insightMapper.myCategoryPreference(userId));
        data.put("regions", insightMapper.myRegionPreference(userId));
        data.put("favorites", favoriteMapper.findByUser(userId).size());
        data.put("comments", commentMapper.countByUser(userId));
        data.put("signups", signupMapper.countByUser(userId));
        data.put("ratings", ratingMapper.countByUser(userId));
        data.put("checkinDays", growthMapper.checkinDays(userId));
        data.put("points", growthMapper.totalPoints(userId));
        data.put("badges", growthMapper.badgeCount(userId));
        data.put("bestQuiz", quizMapper.bestScore(userId));
        return data;
    }

    public Map<String, Object> dashboard() {
        Map<String, Object> totals = new LinkedHashMap<>();
        totals.put("heritage", heritageMapper.countActive());
        totals.put("users", userMapper.countByRole("USER"));
        totals.put("activities", activityMapper.countActive());
        totals.put("signups", signupMapper.countAll());
        totals.put("checked", checkinCodeMapper.countChecked());
        totals.put("comments", commentMapper.countAll());
        totals.put("favorites", favoriteMapper.countAll());
        totals.put("ratings", ratingMapper.countAll());
        totals.put("quiz", quizMapper.countRecords());
        totals.put("wishes", wishMapper.countAll());
        return Map.of(
                "totals", totals,
                "categories", insightMapper.categoryStats(),
                "regions", insightMapper.regionStats(),
                "viewTrend", insightMapper.viewTrend(),
                "userTrend", insightMapper.userTrend(),
                "signupRank", insightMapper.signupRank(),
                "topRated", ratingMapper.topRated(6)
        );
    }

    public void recordSearch(Long userId, String keyword) {
        if (keyword != null && !keyword.isBlank()) {
            insightMapper.insertSearch(userId, keyword.trim());
        }
    }

    public Map<String, Object> searchAssist(Long userId, String prefix) {
        return Map.of(
                "hot", insightMapper.hotKeywords(8),
                "history", userId == null ? List.of() : insightMapper.myKeywords(userId),
                "suggest", prefix == null || prefix.isBlank() ? List.of() : insightMapper.suggest(prefix.trim())
        );
    }

    public List<Map<String, Object>> hot() {
        return insightMapper.hotKeywords(10);
    }
}
