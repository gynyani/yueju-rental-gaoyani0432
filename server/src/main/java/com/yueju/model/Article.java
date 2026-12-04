/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
 * 资讯实体：分类、摘要、正文与阅读量
 */
package com.yueju.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("article")
public class Article {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private String title;
    private String category;
    private String cityCode;
    @TableField(exist = false)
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
