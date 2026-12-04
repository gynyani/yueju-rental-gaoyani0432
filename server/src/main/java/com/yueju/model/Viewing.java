/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 预约看房实体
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
@TableName("viewing_appointment")
public class Viewing {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long houseId;
    @TableField(exist = false)
    private String houseTitle;
    @TableField(exist = false)
    private String coverImg;
    private String name;
    private String phone;
    private LocalDate visitDate;
    private String timeSlot;
    private Integer status;
    private String remark;
    private LocalDateTime createTime;
}
