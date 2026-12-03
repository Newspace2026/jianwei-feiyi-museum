package com.jianwei.feiyi.entity;

import lombok.Data;

import java.time.LocalDateTime;

// 档案评论
@Data
public class Comment {
    private Long id;
    private Long heritageId;
    private Long userId;
    private String userName;
    private String content;
    private Integer status;
    private LocalDateTime createdAt;
}
