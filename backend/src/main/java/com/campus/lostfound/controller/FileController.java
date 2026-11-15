package com.campus.lostfound.controller;

import com.campus.lostfound.common.BusinessException;
import com.campus.lostfound.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Tag(name = "文件", description = "图片上传")
@RestController
@RequestMapping("/api/file")
public class FileController {

    private static final Set<String> ALLOWED = Set.of(".jpg", ".jpeg", ".png", ".gif", ".webp");

    @Value("${app.upload-dir}")
    private String uploadDir;

    @Value("${app.base-url}")
    private String baseUrl;

    @Operation(summary = "上传图片，返回可访问的 URL")
    @PostMapping("/upload")
    public Result<String> upload(@RequestParam("file") MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("文件为空");
        }

        String origin = file.getOriginalFilename();
        String ext = (origin != null && origin.lastIndexOf('.') >= 0)
                ? origin.substring(origin.lastIndexOf('.')).toLowerCase(Locale.ROOT)
                : "";
        if (!ALLOWED.contains(ext)) {
            throw new BusinessException("只支持 jpg / jpeg / png / gif / webp 格式");
        }

        File dir = new File(uploadDir);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new BusinessException(500, "上传目录创建失败：" + uploadDir);
        }

        String filename = UUID.randomUUID().toString().replace("-", "") + ext;
        file.transferTo(new File(dir, filename));

        return Result.ok(baseUrl + "/files/" + filename);
    }
}
