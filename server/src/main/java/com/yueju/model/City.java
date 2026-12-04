/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
 * 城市实体：全国 36 城维度，含大区、层级、区县列表与聚合统计
 */
package com.yueju.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("city")
public class City {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    private String pinyin;
    private String province;
    private String region;
    private String tier;
    private BigDecimal lat;
    private BigDecimal lng;
    private String districts;
    private Integer hot;
    private String coverImg;
    private String intro;
    private Integer status;
    private LocalDateTime createTime;

    @TableField(exist = false)
    private Integer houseCount;
    @TableField(exist = false)
    private Integer communityCount;
    @TableField(exist = false)
    private Integer agentCount;
    @TableField(exist = false)
    private Integer rentAvg;
    @TableField(exist = false)
    private Integer minRent;
    @TableField(exist = false)
    private List<String> districtList;
}
