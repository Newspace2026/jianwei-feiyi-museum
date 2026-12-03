package com.jianwei.feiyi.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

// 活动核销码
public interface CheckinCodeMapper {

    @Insert("INSERT IGNORE INTO signup_checkin (signup_id, activity_id, user_id, code, status, created_at) "
            + "VALUES (#{signupId}, #{activityId}, #{userId}, #{code}, 0, NOW())")
    int insert(@Param("signupId") Long signupId, @Param("activityId") Long activityId,
               @Param("userId") Long userId, @Param("code") String code);

    @Select("SELECT id, signup_id AS signupId, activity_id AS activityId, user_id AS userId, code, status, "
            + "checked_at AS checkedAt FROM signup_checkin WHERE signup_id = #{signupId}")
    Map<String, Object> findBySignup(@Param("signupId") Long signupId);

    @Select("SELECT c.id, c.code, c.status, c.activity_id AS activityId, c.user_id AS userId, "
            + "c.checked_at AS checkedAt, a.title, u.username AS userName "
            + "FROM signup_checkin c INNER JOIN activity a ON a.id = c.activity_id "
            + "INNER JOIN sys_user u ON u.id = c.user_id WHERE c.code = #{code}")
    Map<String, Object> findByCode(@Param("code") String code);

    @Update("UPDATE signup_checkin SET status = 1, checked_at = NOW() WHERE code = #{code} AND status = 0")
    int markChecked(@Param("code") String code);

    @Select("SELECT c.code, c.status, c.checked_at AS checkedAt, c.created_at AS createdAt, "
            + "a.title, a.activity_date AS activityDate, u.username AS userName "
            + "FROM signup_checkin c INNER JOIN activity a ON a.id = c.activity_id "
            + "INNER JOIN sys_user u ON u.id = c.user_id ORDER BY c.created_at DESC LIMIT 100")
    List<Map<String, Object>> findAll();

    @Select("SELECT COUNT(*) FROM signup_checkin WHERE status = 1")
    int countChecked();

    // 取消预约时把未核销的码置为失效，避免旧码仍能入场
    @org.apache.ibatis.annotations.Update("UPDATE signup_checkin c INNER JOIN activity_signup s ON s.id = c.signup_id "
            + "SET c.status = 2 WHERE s.activity_id = #{activityId} AND s.user_id = #{userId} AND c.status = 0")
    int invalidate(@Param("activityId") Long activityId, @Param("userId") Long userId);

    @Select("SELECT c.code, c.status, c.checked_at AS checkedAt, a.title, a.activity_date AS activityDate, "
            + "a.location FROM signup_checkin c INNER JOIN activity a ON a.id = c.activity_id "
            + "WHERE c.user_id = #{userId} AND c.status <> 2 ORDER BY c.created_at DESC")
    List<Map<String, Object>> findByUser(@Param("userId") Long userId);
}
