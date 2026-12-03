package com.jianwei.feiyi.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class FileRecord {
    private Long id;
    private String originalName;
    private String storedName;
    private String filePath;
    private String contentType;
    private Long fileSize;
    private Long uploaderId;
    private LocalDateTime createdAt;
}
