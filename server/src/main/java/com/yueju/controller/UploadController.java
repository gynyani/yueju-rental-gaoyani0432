/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 上传与健康检查接口
 */
package com.yueju.controller;

import com.yueju.common.Result;
import com.yueju.config.AuthInterceptor;
import com.yueju.service.UploadService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class UploadController {

    private final UploadService uploadService;

    public UploadController(UploadService uploadService) {
        this.uploadService = uploadService;
    }

    @PostMapping("/admin/upload")
    public Result<Map<String, Object>> upload(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long adminId,
                                              @RequestParam("file") MultipartFile file) {
        return Result.ok("上传成功", uploadService.save(file));
    }

    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", "UP");
        result.put("service", "yueju-rental-server");
        result.put("time", java.time.LocalDateTime.now().toString());
        return Result.ok(result);
    }
}
