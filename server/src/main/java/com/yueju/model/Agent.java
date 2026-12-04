/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
 * 经纪人实体：服务区域、从业年限、成交与评分
 */
package com.yueju.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("agent")
public class Agent {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private String name;
    private String phone;
    private String agency;
    private String title;
    private String cityCode;
    @TableField(exist = false)
    private String cityName;
    private String district;
    private Integer years;
    private Integer deals;
    private BigDecimal rating;
    private String tags;
    private String intro;
    private Integer status;
    @TableField(exist = false)
    private Integer houseCount;
    private LocalDateTime createTime;
}
