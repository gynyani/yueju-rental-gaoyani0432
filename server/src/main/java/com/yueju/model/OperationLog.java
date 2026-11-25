/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 操作日志实体
 */
package com.yueju.model;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class OperationLog {
    private Long id;
    private Long adminId;
    private String module;
    private String action;
    private String targetId;
    private String detail;
    private String clientIp;
    private LocalDateTime createTime;
}
