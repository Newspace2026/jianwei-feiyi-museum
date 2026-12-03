package com.jianwei.feiyi.controller;

import com.jianwei.feiyi.common.ApiResponse;
import com.jianwei.feiyi.entity.Notice;
import com.jianwei.feiyi.service.CommunityService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// 公告接口：前台取最近几条做滚动条，后台负责新增、修改与删除
@RestController
@RequiredArgsConstructor
public class NoticeController {

    private final CommunityService communityService;

    @GetMapping("/api/notices")
    public ApiResponse<List<Notice>> list(@RequestParam(defaultValue = "5") int limit) {
        return ApiResponse.ok(communityService.notices(limit));
    }

    @GetMapping("/api/admin/notices")
    public ApiResponse<List<Notice>> all() {
        return ApiResponse.ok(communityService.allNotices());
    }

    @PostMapping("/api/admin/notices")
    public ApiResponse<Notice> create(@RequestBody CommunityService.NoticeInput input) {
        return ApiResponse.ok(communityService.saveNotice(null, input));
    }

    @PutMapping("/api/admin/notices/{id}")
    public ApiResponse<Notice> update(@PathVariable Long id, @RequestBody CommunityService.NoticeInput input) {
        return ApiResponse.ok(communityService.saveNotice(id, input));
    }

    @DeleteMapping("/api/admin/notices/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        communityService.deleteNotice(id);
        return ApiResponse.ok();
    }
}
