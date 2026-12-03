package com.jianwei.feiyi.entity;

import lombok.Data;

import java.time.LocalDateTime;

// 浏览足迹（登录用户打开档案时写入）
@Data
public class ViewLog {
    private Long id;
    private Long userId;
    private Long heritageId;
    private LocalDateTime createdAt;
}
