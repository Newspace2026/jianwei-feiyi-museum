package com.jianwei.feiyi.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

// 数据洞察：搜索日志、地域分布、时间轴、趋势与年度报告所需的聚合查询
public interface InsightMapper {

    @Insert("INSERT INTO search_log (user_id, keyword, created_at) VALUES (#{userId}, #{keyword}, NOW())")
    int insertSearch(@Param("userId") Long userId, @Param("keyword") String keyword);

    @Select("SELECT keyword, COUNT(*) AS count FROM search_log GROUP BY keyword ORDER BY count DESC, keyword LIMIT #{n}")
    List<Map<String, Object>> hotKeywords(@Param("n") int n);

    @Select("SELECT keyword FROM search_log WHERE user_id = #{userId} GROUP BY keyword ORDER BY MAX(created_at) DESC LIMIT 8")
    List<String> myKeywords(@Param("userId") Long userId);

    @Select("SELECT id, title FROM heritage_item WHERE status = 1 AND title LIKE CONCAT('%', #{prefix}, '%') LIMIT 8")
    List<Map<String, Object>> suggest(@Param("prefix") String prefix);

    @Select("SELECT region, COUNT(*) AS count, SUM(view_count) AS views FROM heritage_item "
            + "WHERE status = 1 GROUP BY region ORDER BY count DESC")
    List<Map<String, Object>> regionStats();

    @Select("SELECT category, COUNT(*) AS count, SUM(view_count) AS views FROM heritage_item "
            + "WHERE status = 1 GROUP BY category ORDER BY count DESC")
    List<Map<String, Object>> categoryStats();

    @Select("SELECT e.dynasty, e.year_label AS yearLabel, e.note, e.sort_order AS sortOrder, "
            + "h.id, h.title, h.category, h.region, h.cover_url AS coverUrl, h.summary "
            + "FROM heritage_epoch e INNER JOIN heritage_item h ON h.id = e.heritage_id "
            + "WHERE h.status = 1 ORDER BY e.sort_order")
    List<Map<String, Object>> timeline();

    @Select("SELECT DATE_FORMAT(created_at, '%Y-%m-%d') AS day, COUNT(*) AS count FROM heritage_view_log "
            + "WHERE created_at >= DATE_SUB(CURDATE(), INTERVAL 6 DAY) GROUP BY day ORDER BY day")
    List<Map<String, Object>> viewTrend();

    @Select("SELECT DATE_FORMAT(created_at, '%Y-%m-%d') AS day, COUNT(*) AS count FROM sys_user "
            + "WHERE created_at >= DATE_SUB(CURDATE(), INTERVAL 6 DAY) GROUP BY day ORDER BY day")
    List<Map<String, Object>> userTrend();

    @Select("SELECT a.title, COUNT(s.id) AS count FROM activity_signup s "
            + "INNER JOIN activity a ON a.id = s.activity_id WHERE s.status = 1 "
            + "GROUP BY a.id, a.title ORDER BY count DESC LIMIT 6")
    List<Map<String, Object>> signupRank();

    @Select("SELECT h.category, COUNT(*) AS count FROM heritage_view_log v "
            + "INNER JOIN heritage_item h ON h.id = v.heritage_id WHERE v.user_id = #{userId} "
            + "GROUP BY h.category ORDER BY count DESC")
    List<Map<String, Object>> myCategoryPreference(@Param("userId") Long userId);

    @Select("SELECT h.region, COUNT(*) AS count FROM heritage_view_log v "
            + "INNER JOIN heritage_item h ON h.id = v.heritage_id WHERE v.user_id = #{userId} "
            + "GROUP BY h.region ORDER BY count DESC LIMIT 5")
    List<Map<String, Object>> myRegionPreference(@Param("userId") Long userId);

    @Select("SELECT DATE_FORMAT(MIN(created_at), '%Y-%m-%d') AS firstDay, "
            + "DATE_FORMAT(MAX(created_at), '%Y-%m-%d') AS lastDay, COUNT(*) AS views "
            + "FROM heritage_view_log WHERE user_id = #{userId}")
    Map<String, Object> myViewSummary(@Param("userId") Long userId);
}
