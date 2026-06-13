package com.zhipin.controller;

import com.zhipin.common.Result;
import com.zhipin.config.UploadProperties;
import com.zhipin.util.FileValidator;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/upload")
public class UploadController {

    private final UploadProperties uploadProperties;

    public UploadController(UploadProperties uploadProperties) {
        this.uploadProperties = uploadProperties;
    }

    @PostMapping("/image")
    public Result<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return Result.error("请选择文件");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            return Result.error("文件名无效");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return Result.error("只能上传图片文件");
        }

        // Magic Bytes 校验
        try (InputStream is = file.getInputStream()) {
            String validationError = FileValidator.validate(is, originalFilename, "image");
            if (validationError != null) {
                return Result.error(validationError);
            }
        } catch (IOException e) {
            return Result.error("文件校验失败");
        }

        long maxSize = 5L * 1024 * 1024;
        if (file.getSize() > maxSize) {
            return Result.error("图片大小不能超过 5MB");
        }

        String extension = getFileExtension(originalFilename);
        String absoluteUploadBasePath = resolveAbsoluteBasePath();
        String dateFolder = new SimpleDateFormat("yyyy-MM").format(new Date());
        String storageFolder = absoluteUploadBasePath + File.separator + "avatar" + File.separator + dateFolder;

        try {
            Path basePath = Paths.get(absoluteUploadBasePath);
            if (!Files.exists(basePath)) {
                Files.createDirectories(basePath);
            }
            Path avatarPath = Paths.get(absoluteUploadBasePath + File.separator + "avatar");
            if (!Files.exists(avatarPath)) {
                Files.createDirectories(avatarPath);
            }
            Path storagePath = Paths.get(storageFolder);
            if (!Files.exists(storagePath)) {
                Files.createDirectories(storagePath);
            }

            String newFilename = UUID.randomUUID().toString().replace("-", "") + extension;
            String storageFilePath = storageFolder + File.separator + newFilename;
            File destFile = new File(storageFilePath);
            file.transferTo(destFile);

            String accessUrl = uploadProperties.getUrlPrefix() + "/avatar/" + dateFolder + "/" + newFilename;

            Map<String, String> data = new HashMap<>();
            data.put("url", accessUrl);
            data.put("filename", newFilename);
            data.put("originalFilename", originalFilename);

            return Result.success(data);
        } catch (IOException e) {
            return Result.error("文件上传失败: " + e.getMessage());
        }
    }

    @PostMapping("/resume")
    public Result<Map<String, String>> uploadResume(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return Result.error("请选择文件");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            return Result.error("文件名无效");
        }

        String extension = getResumeFileExtension(originalFilename);
        if (extension == null) {
            return Result.error("仅支持 PDF、DOC、DOCX 格式");
        }

        long maxSize = 10L * 1024 * 1024;
        if (file.getSize() > maxSize) {
            return Result.error("文件大小不能超过 10MB");
        }

        String absoluteUploadBasePath = resolveAbsoluteBasePath();
        String storageFolder = absoluteUploadBasePath + File.separator + "resume";

        try {
            Path basePath = Paths.get(storageFolder);
            if (!Files.exists(basePath)) {
                Files.createDirectories(basePath);
            }

            String newFilename = UUID.randomUUID().toString().replace("-", "") + extension;
            String storageFilePath = storageFolder + File.separator + newFilename;
            File destFile = new File(storageFilePath);
            file.transferTo(destFile);

            String accessUrl = uploadProperties.getUrlPrefix() + "/resume/" + newFilename;

            Map<String, String> data = new HashMap<>();
            data.put("url", accessUrl);
            data.put("filename", newFilename);
            data.put("originalFilename", originalFilename);

            return Result.success(data);
        } catch (IOException e) {
            return Result.error("文件上传失败: " + e.getMessage());
        }
    }

    private String resolveAbsoluteBasePath() {
        String configuredPath = uploadProperties.getPath();
        Path configured = Paths.get(configuredPath);
        if (configured.isAbsolute()) {
            return configuredPath;
        }
        String appHome = System.getProperty("user.dir");
        return Paths.get(appHome, configuredPath).toAbsolutePath().toString();
    }

    private String getFileExtension(String filename) {
        int lastDotIndex = filename.lastIndexOf(".");
        if (lastDotIndex > 0) {
            String ext = filename.substring(lastDotIndex).toLowerCase();
            if (ext.equals(".jpg") || ext.equals(".jpeg") || ext.equals(".png") ||
                ext.equals(".gif") || ext.equals(".webp") || ext.equals(".bmp")) {
                return ext;
            }
        }
        return ".jpg";
    }

    private String getResumeFileExtension(String filename) {
        int lastDotIndex = filename.lastIndexOf(".");
        if (lastDotIndex > 0) {
            String ext = filename.substring(lastDotIndex).toLowerCase();
            if (ext.equals(".pdf") || ext.equals(".doc") || ext.equals(".docx")) {
                return ext;
            }
        }
        return null;
    }
}
