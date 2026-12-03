package com.jianwei.feiyi.dto;

import lombok.Data;

import java.time.LocalDateTime;

// 预约展示对象：把活动标题、日期、地点一起带出，避免前端二次查询
@Data
public class SignupView {
    private Long id;
    private Long activityId;
    private Long userId;
    private String userName;
    private Integer status;
    private LocalDateTime createdAt;
    private String title;
    private String activityDate;
    private String season;
    private String location;
    private String category;
    // 核销码与核销时间由服务层从 signup_checkin 表补齐
    private String checkinCode;
    private Integer checked;
    private String checkedAt;
}
