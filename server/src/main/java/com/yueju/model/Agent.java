/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
 * 经纪人实体：服务区域、从业年限、成交与评分
 */
package com.yueju.model;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Agent {

    private Long id;
    private String name;
    private String phone;
    private String agency;
    private String title;
    private String cityCode;
    private String cityName;
    private String district;
    private Integer years;
    private Integer deals;
    private BigDecimal rating;
    private String tags;
    private String intro;
    private Integer status;
    private Integer houseCount;
    private LocalDateTime createTime;
}
