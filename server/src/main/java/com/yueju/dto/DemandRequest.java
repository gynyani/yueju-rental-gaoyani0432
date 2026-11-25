/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 发布租房需求请求
 */
package com.yueju.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import java.time.LocalDate;

@Data
public class DemandRequest {
    private String demandType;
    @NotBlank(message = "请选择意向区域")
    private String district;
    private String layout;
    private Integer budgetMin;
    private Integer budgetMax;
    private LocalDate moveInDate;
    @NotBlank(message = "请输入联系人")
    private String contact;
    @NotBlank(message = "请输入手机号")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "请输入 11 位手机号")
    private String phone;
    private String remark;
}
