package com.jianwei.feiyi.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Favorite {
    private Long id;
    private Long userId;
    private Long heritageId;
    private LocalDateTime createdAt;
}
