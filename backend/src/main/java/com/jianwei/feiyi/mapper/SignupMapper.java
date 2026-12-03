package com.jianwei.feiyi.mapper;

import com.jianwei.feiyi.dto.SignupView;
import com.jianwei.feiyi.entity.ActivitySignup;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface SignupMapper {
    int exists(@Param("activityId") Long activityId, @Param("userId") Long userId);

    int insert(ActivitySignup signup);

    int updateStatus(@Param("activityId") Long activityId, @Param("userId") Long userId, @Param("status") Integer status);

    int countActiveByActivity(Long activityId);

    List<SignupView> findByUser(Long userId);

    List<SignupView> findAll();

    int countByUser(Long userId);

    int countAll();
}
