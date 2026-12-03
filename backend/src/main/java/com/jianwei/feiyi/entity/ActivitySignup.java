package com.jianwei.feiyi.entity;

import lombok.Data;

import java.time.LocalDateTime;

// 活动预约记录（status=1 已预约，0 已取消）
@Data
public class ActivitySignup {
    private Long id;
    private Long activityId;
    private Long userId;
    private Integer status;
    private LocalDateTime createdAt;
}
