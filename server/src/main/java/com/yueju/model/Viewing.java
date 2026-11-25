/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 预约看房实体
 */
package com.yueju.model;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class Viewing {
    private Long id;
    private Long userId;
    private Long houseId;
    private String houseTitle;
    private String coverImg;
    private String name;
    private String phone;
    private LocalDate visitDate;
    private String timeSlot;
    private Integer status;
    private String remark;
    private LocalDateTime createTime;
}
