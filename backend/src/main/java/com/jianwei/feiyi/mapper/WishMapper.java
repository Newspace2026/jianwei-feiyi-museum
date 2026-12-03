package com.jianwei.feiyi.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

// 心愿墙：观众许愿、附议与后台审核
public interface WishMapper {

    @Insert("INSERT INTO wish (user_id, user_name, title, region, reason, support_count, status, created_at) "
            + "VALUES (#{userId}, #{userName}, #{title}, #{region}, #{reason}, 0, 0, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    int insert(Map<String, Object> wish);

    @Select("SELECT id, user_id AS userId, user_name AS userName, title, region, reason, "
            + "support_count AS supportCount, status, created_at AS createdAt FROM wish "
            + "WHERE status = 1 ORDER BY support_count DESC, created_at DESC LIMIT 60")
    List<Map<String, Object>> findPublished();

    @Select("SELECT id, user_id AS userId, user_name AS userName, title, region, reason, "
            + "support_count AS supportCount, status, created_at AS createdAt FROM wish "
            + "ORDER BY created_at DESC LIMIT 100")
    List<Map<String, Object>> findAll();

    @Select("SELECT id, user_id AS userId, title, status FROM wish WHERE id = #{id}")
    Map<String, Object> findById(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM wish_support WHERE wish_id = #{wishId} AND user_id = #{userId}")
    int supportExists(@Param("wishId") Long wishId, @Param("userId") Long userId);

    @Insert("INSERT INTO wish_support (wish_id, user_id, created_at) VALUES (#{wishId}, #{userId}, NOW())")
    int insertSupport(@Param("wishId") Long wishId, @Param("userId") Long userId);

    @Update("UPDATE wish SET support_count = support_count + 1 WHERE id = #{id}")
    int increaseSupport(@Param("id") Long id);

    @Update("UPDATE wish SET status = #{status} WHERE id = #{id}")
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    @Select("SELECT COUNT(*) FROM wish")
    int countAll();

    @Select("SELECT COUNT(*) FROM wish WHERE status = 0")
    int countPending();
}
