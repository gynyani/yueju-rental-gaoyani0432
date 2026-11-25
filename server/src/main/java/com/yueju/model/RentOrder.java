/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 租赁订单实体
 */
package com.yueju.model;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class RentOrder {
    private Long id;
    private String orderNo;
    private Long userId;
    private Long houseId;
    private String houseTitle;
    private String userName;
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
