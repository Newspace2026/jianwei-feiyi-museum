package com.jianwei.feiyi.service;

import com.jianwei.feiyi.common.BusinessException;
import com.jianwei.feiyi.mapper.CommentMapper;
import com.jianwei.feiyi.mapper.FavoriteMapper;
import com.jianwei.feiyi.mapper.GrowthMapper;
import com.jianwei.feiyi.mapper.MessageMapper;
import com.jianwei.feiyi.mapper.QuizMapper;
import com.jianwei.feiyi.mapper.SignupMapper;
import com.jianwei.feiyi.mapper.ViewLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// 成长体系：每日签到、积分流水与徽章自动授予；徽章达成时同时发一条站内消息
@Service
@RequiredArgsConstructor
public class GrowthService {

    private final GrowthMapper growthMapper;
    private final MessageMapper messageMapper;
    private final ViewLogMapper viewLogMapper;
    private final FavoriteMapper favoriteMapper;
    private final CommentMapper commentMapper;
    private final SignupMapper signupMapper;
    private final QuizMapper quizMapper;

    @Transactional
    public Map<String, Object> checkin(Long userId) {
        LocalDate today = LocalDate.now();
        String date = today.toString();
        if (growthMapper.checkedToday(userId, date) > 0) {
            throw new BusinessException(409, "今天已经签过到了");
        }
        // 昨天签过则连续天数 +1，否则重新从 1 开始；连续越久奖励越高，封顶 20 分
        Map<String, Object> last = growthMapper.lastCheckin(userId);
        int streak = 1;
        if (last != null && last.get("checkinDate") != null) {
            String lastDay = String.valueOf(last.get("checkinDate")).substring(0, 10);
            if (LocalDate.parse(lastDay).plusDays(1).equals(today)) {
                streak = Integer.parseInt(String.valueOf(last.get("streak"))) + 1;
            }
        }
        int points = 10 + Math.min(streak - 1, 5) * 2;
        growthMapper.insertCheckin(userId, date, streak, points);
        award(userId, "checkin", points, "连续签到第 " + streak + " 天");
        return Map.of("streak", streak, "points", points, "date", date, "total", growthMapper.totalPoints(userId));
    }

    @Transactional
    public void award(Long userId, String action, int points, String note) {
        if (userId == null) {
            return;
        }
        growthMapper.insertPoint(userId, action, points, note);
        evaluateBadges(userId);
    }

    // 按徽章规则逐条比对当前累计数据，达标且未获得的写入 user_badge 并推送消息
    @Transactional
    public List<String> evaluateBadges(Long userId) {
        Set<Long> earned = new HashSet<>(growthMapper.earnedBadgeIds(userId));
        int views = viewLogMapper.countByUser(userId);
        int favorites = favoriteMapper.findByUser(userId).size();
        int comments = commentMapper.countByUser(userId);
        int checkins = growthMapper.checkinDays(userId);
        int signups = signupMapper.countByUser(userId);
        int bestQuiz = quizMapper.bestScore(userId);
        List<String> unlocked = new ArrayList<>();
        for (Map<String, Object> badge : growthMapper.allBadges()) {
            Long badgeId = Long.valueOf(String.valueOf(badge.get("id")));
            if (earned.contains(badgeId)) {
                continue;
            }
            String rule = String.valueOf(badge.get("ruleType"));
            int threshold = Integer.parseInt(String.valueOf(badge.get("threshold")));
            int current = switch (rule) {
                case "view" -> views;
                case "favorite" -> favorites;
                case "comment" -> comments;
                case "checkin" -> checkins;
                case "signup" -> signups;
                case "quiz", "quiz_full" -> bestQuiz;
                default -> 0;
            };
            if (current >= threshold) {
                growthMapper.grantBadge(userId, badgeId);
                String name = String.valueOf(badge.get("name"));
                unlocked.add(name);
                messageMapper.insert(userId, "badge", "获得徽章「" + name + "」",
                        String.valueOf(badge.get("description")), "/profile");
            }
        }
        return unlocked;
    }

    public Map<String, Object> summary(Long userId) {
        List<Map<String, Object>> badges = new ArrayList<>();
        Set<Long> earned = new HashSet<>(growthMapper.earnedBadgeIds(userId));
        for (Map<String, Object> badge : growthMapper.allBadges()) {
            Long badgeId = Long.valueOf(String.valueOf(badge.get("id")));
            badge.put("earned", earned.contains(badgeId));
            badges.add(badge);
        }
        String today = LocalDate.now().toString();
        return Map.of(
                "points", growthMapper.totalPoints(userId),
                "checkedToday", growthMapper.checkedToday(userId, today) > 0,
                "checkinDays", growthMapper.checkinDays(userId),
                "checkinHistory", growthMapper.checkinHistory(userId),
                "recentPoints", growthMapper.recentPoints(userId),
                "badges", badges,
                "badgeCount", earned.size()
        );
    }
}
