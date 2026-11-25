/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 图片上传：类型白名单、UUID 重命名、本地静态访问
 */
package com.yueju.service;

import com.yueju.common.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class UploadService {

    private static final List<String> ALLOWED = Arrays.asList("jpg", "jpeg", "png", "gif", "webp");

    @Value("${yueju.upload-dir:./uploads}")
    private String uploadDir;

    public Map<String, Object> save(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的图片");
        }
        String original = file.getOriginalFilename();
        if (original == null || !original.contains(".")) {
            throw new BusinessException("图片缺少扩展名");
        }
        String ext = original.substring(original.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED.contains(ext)) {
            throw new BusinessException("仅支持 jpg、jpeg、png、gif、webp 格式");
        }
        if (file.getSize() > 8 * 1024 * 1024) {
            throw new BusinessException("单张图片不能超过 8MB");
        }
        try {
            Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
            Path target = dir.resolve(filename);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("filename", filename);
            result.put("url", "/api/uploads/" + filename);
            result.put("size", file.getSize());
            return result;
        } catch (Exception ex) {
            throw new BusinessException("图片保存失败，请重试");
        }
    }
}
