package com.jianwei.feiyi.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

// 成长体系：签到、积分流水与徽章
public interface GrowthMapper {

    @Select("SELECT COUNT(*) FROM user_checkin WHERE user_id = #{userId} AND checkin_date = #{date}")
    int checkedToday(@Param("userId") Long userId, @Param("date") String date);

    @Select("SELECT checkin_date AS checkinDate, streak FROM user_checkin "
            + "WHERE user_id = #{userId} ORDER BY checkin_date DESC LIMIT 1")
    Map<String, Object> lastCheckin(@Param("userId") Long userId);

    @Insert("INSERT INTO user_checkin (user_id, checkin_date, streak, points, created_at) "
            + "VALUES (#{userId}, #{date}, #{streak}, #{points}, NOW())")
    int insertCheckin(@Param("userId") Long userId, @Param("date") String date,
                      @Param("streak") int streak, @Param("points") int points);

    @Select("SELECT COUNT(*) FROM user_checkin WHERE user_id = #{userId}")
    int checkinDays(@Param("userId") Long userId);

    @Select("SELECT DATE_FORMAT(checkin_date, '%Y-%m-%d') AS day, streak, points FROM user_checkin "
            + "WHERE user_id = #{userId} ORDER BY checkin_date DESC LIMIT 30")
    List<Map<String, Object>> checkinHistory(@Param("userId") Long userId);

    @Insert("INSERT INTO point_log (user_id, action, points, note, created_at) "
            + "VALUES (#{userId}, #{action}, #{points}, #{note}, NOW())")
    int insertPoint(@Param("userId") Long userId, @Param("action") String action,
                    @Param("points") int points, @Param("note") String note);

    @Select("SELECT COALESCE(SUM(points), 0) FROM point_log WHERE user_id = #{userId}")
    int totalPoints(@Param("userId") Long userId);

    @Select("SELECT action, points, note, created_at AS createdAt FROM point_log "
            + "WHERE user_id = #{userId} ORDER BY created_at DESC LIMIT 20")
    List<Map<String, Object>> recentPoints(@Param("userId") Long userId);

    @Select("SELECT id, code, name, description, icon, rule_type AS ruleType, threshold, sort_order AS sortOrder "
            + "FROM badge ORDER BY sort_order")
    List<Map<String, Object>> allBadges();

    @Select("SELECT badge_id FROM user_badge WHERE user_id = #{userId}")
    List<Long> earnedBadgeIds(@Param("userId") Long userId);

    @Insert("INSERT IGNORE INTO user_badge (user_id, badge_id, created_at) VALUES (#{userId}, #{badgeId}, NOW())")
    int grantBadge(@Param("userId") Long userId, @Param("badgeId") Long badgeId);

    @Select("SELECT COUNT(*) FROM user_badge WHERE user_id = #{userId}")
    int badgeCount(@Param("userId") Long userId);
}
