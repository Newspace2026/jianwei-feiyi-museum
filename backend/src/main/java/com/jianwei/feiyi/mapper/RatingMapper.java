package com.jianwei.feiyi.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

// 档案五星评分：同一用户重复评分时覆盖旧分数
public interface RatingMapper {

    @Select("SELECT COALESCE(ROUND(AVG(score), 1), 0) AS average, COUNT(*) AS total "
            + "FROM heritage_rating WHERE heritage_id = #{heritageId}")
    Map<String, Object> summary(@Param("heritageId") Long heritageId);

    @Select("SELECT score FROM heritage_rating WHERE heritage_id = #{heritageId} AND user_id = #{userId}")
    Integer myScore(@Param("heritageId") Long heritageId, @Param("userId") Long userId);

    @Insert("INSERT INTO heritage_rating (heritage_id, user_id, score, created_at) "
            + "VALUES (#{heritageId}, #{userId}, #{score}, NOW()) "
            + "ON DUPLICATE KEY UPDATE score = #{score}, created_at = NOW()")
    int upsert(@Param("heritageId") Long heritageId, @Param("userId") Long userId, @Param("score") int score);

    @Select("SELECT h.id, h.title, h.region, h.category, h.cover_url AS coverUrl, "
            + "ROUND(AVG(r.score), 1) AS average, COUNT(r.id) AS total "
            + "FROM heritage_rating r INNER JOIN heritage_item h ON h.id = r.heritage_id "
            + "WHERE h.status = 1 GROUP BY h.id, h.title, h.region, h.category, h.cover_url "
            + "ORDER BY average DESC, total DESC LIMIT #{n}")
    List<Map<String, Object>> topRated(@Param("n") int n);

    @Select("SELECT COUNT(*) FROM heritage_rating WHERE user_id = #{userId}")
    int countByUser(@Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM heritage_rating")
    int countAll();
}
