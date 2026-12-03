package com.jianwei.feiyi.entity;

import lombok.Data;

import java.time.LocalDate;

@Data
public class Activity {
    private Long id;
    private String title;
    private LocalDate activityDate;
    private String season;
    private String location;
    private String category;
    private Integer seats;
    private Integer status;
    private String coverUrl;
}
