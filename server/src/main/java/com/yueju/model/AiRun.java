/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * AI 调用审计实体
 */
package com.yueju.model;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AiRun {
    private Long id;
    private String feature;
    private String model;
    private String promptVersion;
    private String inputDigest;
    private String outputDigest;
    private Integer promptTokens;
    private Integer completionTokens;
    private Integer totalTokens;
    private Integer latencyMs;
    private String status;
    private String traceJson;
    private LocalDateTime createTime;
}
