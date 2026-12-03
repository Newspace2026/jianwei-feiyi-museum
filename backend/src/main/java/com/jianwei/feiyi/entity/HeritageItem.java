package com.jianwei.feiyi.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class HeritageItem {
    private Long id;
    private String title;
    private String category;
    private String region;
    private String era;
    private String summary;
    private String description;
    private String history;
    private String inheritance;
    private String publicRecord;
    private String coverUrl;
    private String glyph;
    private String accent;
    private String tags;
    private Integer featured;
    private Integer status;
    private Integer viewCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
