package com.jianwei.feiyi.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

// 站内消息
public interface MessageMapper {

    @Insert("INSERT INTO message (user_id, type, title, content, link, is_read, created_at) "
            + "VALUES (#{userId}, #{type}, #{title}, #{content}, #{link}, 0, NOW())")
    int insert(@Param("userId") Long userId, @Param("type") String type, @Param("title") String title,
               @Param("content") String content, @Param("link") String link);

    @Select("SELECT id, type, title, content, link, is_read AS isRead, created_at AS createdAt "
            + "FROM message WHERE user_id = #{userId} ORDER BY created_at DESC LIMIT 50")
    List<Map<String, Object>> findByUser(@Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM message WHERE user_id = #{userId} AND is_read = 0")
    int unreadCount(@Param("userId") Long userId);

    @Update("UPDATE message SET is_read = 1 WHERE id = #{id} AND user_id = #{userId}")
    int markRead(@Param("id") Long id, @Param("userId") Long userId);

    @Update("UPDATE message SET is_read = 1 WHERE user_id = #{userId}")
    int markAllRead(@Param("userId") Long userId);
}
