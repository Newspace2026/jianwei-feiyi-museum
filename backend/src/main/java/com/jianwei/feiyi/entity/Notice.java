package com.jianwei.feiyi.entity;

import lombok.Data;

import java.time.LocalDateTime;

// 站内公告
@Data
public class Notice {
    private Long id;
    private String title;
    private String content;
    private String level;
    private Integer status;
    private LocalDateTime createdAt;
}
