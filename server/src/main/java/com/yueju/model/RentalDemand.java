/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 租房需求实体
 */
package com.yueju.model;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class RentalDemand {
    private Long id;
    private Long userId;
    private String demandType;
    private String district;
    private String layout;
    private Integer budgetMin;
    private Integer budgetMax;
    private LocalDate moveInDate;
    private String contact;
    private String phone;
    private String remark;
    private Integer status;
    private LocalDateTime createTime;
}
