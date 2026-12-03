package com.jianwei.feiyi.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

// 评论盖楼回复与点赞
public interface CommentExtraMapper {

    @Select("SELECT id, comment_id AS commentId, user_id AS userId, user_name AS userName, content, "
            + "created_at AS createdAt FROM comment_reply WHERE comment_id = #{commentId} ORDER BY created_at")
    List<Map<String, Object>> replies(@Param("commentId") Long commentId);

    @Insert("INSERT INTO comment_reply (comment_id, user_id, user_name, content, created_at) "
            + "VALUES (#{commentId}, #{userId}, #{userName}, #{content}, NOW())")
    int insertReply(@Param("commentId") Long commentId, @Param("userId") Long userId,
                    @Param("userName") String userName, @Param("content") String content);

    @Delete("DELETE FROM comment_reply WHERE id = #{id}")
    int deleteReply(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM comment_like WHERE comment_id = #{commentId}")
    int likeCount(@Param("commentId") Long commentId);

    @Select("SELECT COUNT(*) FROM comment_like WHERE comment_id = #{commentId} AND user_id = #{userId}")
    int liked(@Param("commentId") Long commentId, @Param("userId") Long userId);

    @Insert("INSERT IGNORE INTO comment_like (comment_id, user_id, created_at) VALUES (#{commentId}, #{userId}, NOW())")
    int insertLike(@Param("commentId") Long commentId, @Param("userId") Long userId);

    @Delete("DELETE FROM comment_like WHERE comment_id = #{commentId} AND user_id = #{userId}")
    int deleteLike(@Param("commentId") Long commentId, @Param("userId") Long userId);
}
