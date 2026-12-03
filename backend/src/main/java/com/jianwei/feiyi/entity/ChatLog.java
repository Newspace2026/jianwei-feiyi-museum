package com.jianwei.feiyi.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ChatLog {
    private Long id;
    private Long userId;
    private String userName;
    private String question;
    private String answer;
    private String source;
    private LocalDateTime createdAt;
}
