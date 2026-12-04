/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 求租需求实体
 */
package com.yueju.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("rental_demand")
public class RentalDemand {
    @TableId(value = "id", type = IdType.AUTO)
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
