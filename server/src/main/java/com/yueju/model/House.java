/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 房源实体：租赁场景字段（月租、户型、地铁、标签、图集）
 */
package com.yueju.model;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class House {

    public static final int STATUS_OFFLINE = 0;
    public static final int STATUS_ONLINE = 1;

    private Long id;
    private Long typeId;
    private String typeName;
    private Long communityId;
    private String communityName;
    private Long agentId;
    private String agentName;
    private String title;
    private String subtitle;
    private String cityCode;
    private String cityName;
    private String district;
    private String street;
    private String address;
    private String layout;
    private Integer roomCount;
    private Integer hallCount;
    private BigDecimal area;
    private Integer floor;
    private Integer totalFloor;
    private String orientation;
    private String decoration;
    private Integer monthlyRent;
    private String depositRule;
    private Integer serviceFee;
    private String metroLine;
    private String metroStation;
    private Integer metroDistance;
    private String tags;
    private String coverImg;
    private String gallery;
    private String intro;
    private String highlights;
    private BigDecimal lat;
    private BigDecimal lng;
    private Integer elevator;
    private Integer viewCount;
    private LocalDate availableDate;
    private Integer status;
    private Integer featured;
    private LocalDate publishTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
