/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 操作日志服务
 */
package com.yueju.service;

import com.yueju.model.OperationLog;
import com.yueju.repository.AdminRepository;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletRequest;

@Service
public class LogService {

    private final AdminRepository adminRepository;

    public LogService(AdminRepository adminRepository) {
        this.adminRepository = adminRepository;
    }

    public void record(Long adminId, String module, String action, Object targetId,
                       String detail, HttpServletRequest request) {
        OperationLog log = new OperationLog();
        log.setAdminId(adminId);
        log.setModule(module);
        log.setAction(action);
        log.setTargetId(targetId == null ? "" : String.valueOf(targetId));
        log.setDetail(detail);
        log.setClientIp(clientIp(request));
        adminRepository.insertLog(log);
    }

    private String clientIp(HttpServletRequest request) {
        if (request == null) {
            return "127.0.0.1";
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
