/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 申请租房请求
 */
package com.yueju.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;

@Data
public class OrderApplyRequest {
    @NotNull(message = "请选择房源")
    private Long houseId;
    @NotNull(message = "请选择起租日期")
    private LocalDate startDate;
    @NotNull(message = "请选择租期")
    @Min(value = 1, message = "最短租 1 个月")
    @Max(value = 24, message = "最长租 24 个月")
    private Integer months;
    private String remark;
}
