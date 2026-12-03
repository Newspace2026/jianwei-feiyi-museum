package com.jianwei.feiyi.service;

import com.jianwei.feiyi.common.BusinessException;
import com.jianwei.feiyi.entity.FileRecord;
import com.jianwei.feiyi.mapper.FileRecordMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

// 文件存储：图片落到本地 uploads 目录（文件名用 UUID 防止冲突），数据库只存元信息与路径
@Service
@RequiredArgsConstructor
public class FileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif");
    private final FileRecordMapper fileRecordMapper;

    @Value("${app.upload-dir:}")
    private String configuredUploadDir;

    private Path uploadDir;

    @PostConstruct
    public void initialize() throws IOException {
        // 上传目录可由 app.upload-dir 指定，未指定时默认用“项目运行目录/uploads”，启动时自动创建
        uploadDir = configuredUploadDir == null || configuredUploadDir.isBlank()
                ? Path.of(System.getProperty("user.dir"), "uploads").toAbsolutePath().normalize()
                : Path.of(configuredUploadDir).toAbsolutePath().normalize();
        Files.createDirectories(uploadDir);
    }

    public FileView store(MultipartFile file, Long uploaderId) {
        // 三层校验：非空 → 不超过 5MB → 扩展名白名单，避免上传可执行文件
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "请选择要上传的图片");
        }
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new BusinessException(413, "文件不能超过 5MB");
        }
        String originalName = file.getOriginalFilename() == null ? "image" : file.getOriginalFilename();
        String extension = extensionOf(originalName);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException(400, "仅支持 JPG、PNG、WEBP 或 GIF 图片");
        }
        String storedName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        // 解析后的真实路径必须仍在上传目录内，防止路径穿越写到别的地方
        Path target = uploadDir.resolve(storedName).normalize();
        if (!target.startsWith(uploadDir)) {
            throw new BusinessException(400, "文件路径不合法");
        }
        try {
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            throw new BusinessException(500, "文件保存失败");
        }

        FileRecord record = new FileRecord();
        record.setOriginalName(originalName);
        record.setStoredName(storedName);
        record.setFilePath(target.toString());
        record.setContentType(file.getContentType());
        record.setFileSize(file.getSize());
        record.setUploaderId(uploaderId);
        fileRecordMapper.insert(record);
        return view(record);
    }

    public DownloadFile load(String storedName) {
        FileRecord record = fileRecordMapper.findByStoredName(storedName);
        if (record == null) {
            throw new BusinessException(404, "文件不存在");
        }
        Path path = Path.of(record.getFilePath()).toAbsolutePath().normalize();
        if (!path.startsWith(uploadDir) || !Files.exists(path)) {
            throw new BusinessException(404, "文件不存在");
        }
        return new DownloadFile(record, new FileSystemResource(path));
    }

    public FileView view(FileRecord record) {
        // 对外只暴露接口地址（/api/files/{名}），不把服务器磁盘绝对路径返回给前端
        String url = "/api/files/" + record.getStoredName();
        return new FileView(
                record.getId(),
                record.getOriginalName(),
                record.getStoredName(),
                url,
                url + "/download",
                record.getContentType(),
                record.getFileSize()
        );
    }

    private String extensionOf(String filename) {
        int index = filename.lastIndexOf('.');
        return index < 0 ? "" : filename.substring(index + 1).toLowerCase(Locale.ROOT);
    }

    public record FileView(
            Long id,
            String originalName,
            String storedName,
            String url,
            String downloadUrl,
            String contentType,
            Long size
    ) {
    }

    public record DownloadFile(FileRecord record, Resource resource) {
    }
}
