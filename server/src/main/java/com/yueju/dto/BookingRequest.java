/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 预约看房请求
 */
package com.yueju.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import java.time.LocalDate;

@Data
public class BookingRequest {
    @NotNull(message = "请选择房源")
    private Long houseId;
    @NotBlank(message = "请输入称呼")
    private String name;
    @NotBlank(message = "请输入手机号")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "请输入 11 位手机号")
    private String phone;
    @NotNull(message = "请选择看房日期")
    private LocalDate visitDate;
    @NotBlank(message = "请选择看房时段")
    private String timeSlot;
    private String remark;
}
