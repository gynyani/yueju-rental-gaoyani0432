/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 通勤地标（用于本地距离与时间估算）
 */
package com.yueju.model;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class Poi {
    private Long id;
    private String name;
    private String type;
    private String district;
    private BigDecimal lat;
    private BigDecimal lng;
    private String remark;
}
