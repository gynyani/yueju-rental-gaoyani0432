/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
 * 资讯实体：分类、摘要、正文与阅读量
 */
package com.yueju.model;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class Article {

    private Long id;
    private String title;
    private String category;
    private String cityCode;
    private String cityName;
    private String coverImg;
    private String summary;
    private String content;
    private String author;
    private Integer views;
    private String tags;
    private LocalDate publishTime;
    private Integer status;
    private LocalDateTime createTime;
}
