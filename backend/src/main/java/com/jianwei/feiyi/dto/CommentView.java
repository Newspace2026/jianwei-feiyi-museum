package com.jianwei.feiyi.dto;

import lombok.Data;

import java.time.LocalDateTime;

// 评论展示对象：带上所属档案标题，前台列表与后台表格共用
@Data
public class CommentView {
    private Long id;
    private Long heritageId;
    private String heritageTitle;
    private Long userId;
    private String userName;
    private String content;
    private Integer status;
    private LocalDateTime createdAt;
    // 盖楼与点赞数据由服务层补齐
    private Integer likeCount;
    private Boolean liked;
    private java.util.List<java.util.Map<String, Object>> replies;
}
