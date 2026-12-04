/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-12-04
 * 首页轮播图（Banner）实体：标题、副标题、配图、跳转链接与排序
 */
package com.yueju.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("banner")
public class Banner {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private String title;
    private String subtitle;
    private String imageUrl;
    private String linkUrl;
    private String cityCode;
    private Integer sort;
    private Integer status;
    private LocalDateTime createTime;
}
