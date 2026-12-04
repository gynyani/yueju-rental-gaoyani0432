/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
 * 小区实体：建成年代、物业、均价与在租数量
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
@TableName("community")
public class Community {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private String name;
    private String cityCode;
    @TableField(exist = false)
    private String cityName;
    private String district;
    private String area;
    private String address;
    private Integer buildYear;
    private Integer buildingCount;
    private Integer householdCount;
    private BigDecimal greenRate;
    private BigDecimal parkingRate;
    private BigDecimal propertyFee;
    private String developer;
    private String propertyCompany;
    private Integer avgUnitPrice;
    private Integer rentAvg;
    private String metroLine;
    private String metroStation;
    private Integer metroDistance;
    private String tags;
    private String coverImg;
    private String intro;
    private BigDecimal lat;
    private BigDecimal lng;
    private Integer status;
    @TableField(exist = false)
    private Integer houseCount;
    private LocalDateTime createTime;
}
