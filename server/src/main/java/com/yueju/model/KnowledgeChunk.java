/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 本地知识库分片（RAG）
 */
package com.yueju.model;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class KnowledgeChunk {
    private Long id;
    private String docTitle;
    private String section;
    private String content;
    private String keywords;
    private Integer tokenCount;
    private LocalDateTime createTime;
}
