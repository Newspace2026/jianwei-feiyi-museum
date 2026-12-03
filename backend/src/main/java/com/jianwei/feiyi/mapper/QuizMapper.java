package com.jianwei.feiyi.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

// 知识闯关：题库随机抽题、成绩落库与排行榜
public interface QuizMapper {

    @Select("SELECT id, question, option_a AS optionA, option_b AS optionB, option_c AS optionC, "
            + "option_d AS optionD, answer, analysis, category FROM quiz_question "
            + "WHERE status = 1 ORDER BY RAND() LIMIT #{n}")
    List<Map<String, Object>> pick(@Param("n") int n);

    @Select("SELECT id, question, option_a AS optionA, option_b AS optionB, option_c AS optionC, "
            + "option_d AS optionD, answer, analysis, category, status FROM quiz_question ORDER BY id")
    List<Map<String, Object>> findAll();

    @Select("SELECT answer FROM quiz_question WHERE id = #{id}")
    String answerOf(@Param("id") Long id);

    @Insert("INSERT INTO quiz_question (question, option_a, option_b, option_c, option_d, answer, analysis, category, status) "
            + "VALUES (#{question}, #{a}, #{b}, #{c}, #{d}, #{answer}, #{analysis}, #{category}, 1)")
    int insertQuestion(@Param("question") String question, @Param("a") String a, @Param("b") String b,
                       @Param("c") String c, @Param("d") String d, @Param("answer") String answer,
                       @Param("analysis") String analysis, @Param("category") String category);

    @org.apache.ibatis.annotations.Delete("DELETE FROM quiz_question WHERE id = #{id}")
    int deleteQuestion(@Param("id") Long id);

    @Insert("INSERT INTO quiz_record (user_id, user_name, score, total, correct, created_at) "
            + "VALUES (#{userId}, #{userName}, #{score}, #{total}, #{correct}, NOW())")
    int insertRecord(@Param("userId") Long userId, @Param("userName") String userName,
                     @Param("score") int score, @Param("total") int total, @Param("correct") int correct);

    @Select("SELECT user_name AS userName, MAX(score) AS score, COUNT(*) AS attempts "
            + "FROM quiz_record GROUP BY user_id, user_name ORDER BY score DESC, attempts ASC LIMIT #{n}")
    List<Map<String, Object>> leaderboard(@Param("n") int n);

    @Select("SELECT id, score, total, correct, created_at AS createdAt FROM quiz_record "
            + "WHERE user_id = #{userId} ORDER BY created_at DESC LIMIT 10")
    List<Map<String, Object>> myRecords(@Param("userId") Long userId);

    @Select("SELECT id, user_name AS userName, score, total, correct, created_at AS createdAt "
            + "FROM quiz_record ORDER BY created_at DESC LIMIT 500")
    List<Map<String, Object>> findAllRecords();

    @Select("SELECT COALESCE(MAX(score), 0) FROM quiz_record WHERE user_id = #{userId}")
    int bestScore(@Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM quiz_record")
    int countRecords();
}
