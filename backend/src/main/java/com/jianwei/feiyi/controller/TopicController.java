package com.jianwei.feiyi.controller;

import com.jianwei.feiyi.common.ApiResponse;
import com.jianwei.feiyi.service.TopicService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

// 专题合集：前台按策展顺序浏览，后台维护标题、封面与包含的档案
@RestController
@RequiredArgsConstructor
public class TopicController {

    private final TopicService topicService;

    @GetMapping("/api/topics")
    public ApiResponse<List<Map<String, Object>>> list() {
        return ApiResponse.ok(topicService.list());
    }

    @GetMapping("/api/topics/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        return ApiResponse.ok(topicService.detail(id));
    }

    @GetMapping("/api/admin/topics")
    public ApiResponse<List<Map<String, Object>>> all() {
        return ApiResponse.ok(topicService.all());
    }

    @PostMapping("/api/admin/topics")
    public ApiResponse<Void> create(@RequestBody TopicService.TopicInput input) {
        topicService.save(null, input);
        return ApiResponse.ok();
    }

    @PutMapping("/api/admin/topics/{id}")
    public ApiResponse<Void> update(@PathVariable Long id, @RequestBody TopicService.TopicInput input) {
        topicService.save(id, input);
        return ApiResponse.ok();
    }

    @DeleteMapping("/api/admin/topics/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        topicService.delete(id);
        return ApiResponse.ok();
    }
}
