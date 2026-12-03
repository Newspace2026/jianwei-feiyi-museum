package com.jianwei.feiyi.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserAccount {
    private Long id;
    private String username;
    private String email;
    private String passwordHash;
    private String role;
    private Integer status;
    private LocalDateTime createdAt;
}
