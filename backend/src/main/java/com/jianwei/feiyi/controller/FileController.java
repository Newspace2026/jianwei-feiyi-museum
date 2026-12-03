package com.jianwei.feiyi.controller;

import com.jianwei.feiyi.common.ApiResponse;
import com.jianwei.feiyi.config.AuthSession;
import com.jianwei.feiyi.service.FileStorageService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

// 文件接口：/api/admin/files 负责上传（管理员），/api/files/{名} 负责在线预览与下载
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class FileController {

    private final FileStorageService fileStorageService;

    @PostMapping("/admin/files")
    public ApiResponse<FileStorageService.FileView> upload(
            @RequestParam("file") MultipartFile file,
            HttpSession session
    ) {
        // 上传时记录上传人；返回的 url 可直接写进馆藏的 coverUrl
        AuthSession.SessionUser user = (AuthSession.SessionUser) session.getAttribute(AuthSession.LOGIN_USER);
        return ApiResponse.ok(fileStorageService.store(file, user.id()));
    }

    @GetMapping("/files/{storedName}")
    public ResponseEntity<Resource> preview(@PathVariable String storedName) {
        return response(storedName, false);
    }

    @GetMapping("/files/{storedName}/download")
    public ResponseEntity<Resource> download(@PathVariable String storedName) {
        return response(storedName, true);
    }

    private ResponseEntity<Resource> response(String storedName, boolean attachment) {
        // 同一个文件用 Content-Disposition 区分：inline 浏览器直接看，attachment 触发下载
        FileStorageService.DownloadFile file = fileStorageService.load(storedName);
        String contentType = file.record().getContentType() == null
                ? MediaType.APPLICATION_OCTET_STREAM_VALUE
                : file.record().getContentType();
        ContentDisposition disposition = (attachment ? ContentDisposition.attachment() : ContentDisposition.inline())
                .filename(file.record().getOriginalName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType(contentType))
                .contentLength(file.record().getFileSize())
                .body(file.resource());
    }
}
