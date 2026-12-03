package com.jianwei.feiyi.controller;

import com.jianwei.feiyi.common.ApiResponse;
import com.jianwei.feiyi.mapper.AdminLogMapper;
import com.jianwei.feiyi.service.ExportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

// 后台数据导出与操作日志
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminExtraController {

    private final ExportService exportService;
    private final AdminLogMapper adminLogMapper;

    @GetMapping("/export/types")
    public ApiResponse<List<Map<String, Object>>> types() {
        return ApiResponse.ok(exportService.catalogue());
    }

    // 直接返回文件流，前端用 a 标签或 Blob 下载
    @GetMapping("/export/{type}")
    public ResponseEntity<byte[]> download(@PathVariable String type) {
        byte[] data = exportService.export(type);
        String fileName = "见微-" + type + "-" + System.currentTimeMillis() + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(fileName, StandardCharsets.UTF_8).build().toString())
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(data);
    }

    @GetMapping("/logs")
    public ApiResponse<List<Map<String, Object>>> logs() {
        return ApiResponse.ok(adminLogMapper.recent());
    }
}
