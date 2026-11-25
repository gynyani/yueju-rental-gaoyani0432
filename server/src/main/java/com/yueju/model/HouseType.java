/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 房源分类实体
 */
package com.yueju.model;

import lombok.Data;

@Data
public class HouseType {
    private Long id;
    private String typeName;
    private String remark;
    private Integer houseCount;
}
