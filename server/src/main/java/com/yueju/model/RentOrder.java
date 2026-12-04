/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 租赁订单实体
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
@TableName("rent_order")
public class RentOrder {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private Long userId;
    private Long houseId;
    @TableField(exist = false)
    private String houseTitle;
    @TableField(exist = false)
    private String userName;
    @TableField(exist = false)
    private String coverImg;
    private LocalDate startDate;
    private Integer months;
    private Integer monthlyRent;
    private Integer depositAmount;
    private Integer totalAmount;
    private Integer status;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
