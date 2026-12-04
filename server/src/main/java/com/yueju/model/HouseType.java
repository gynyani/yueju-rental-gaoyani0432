/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 房源分类实体
 */
package com.yueju.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("house_type")
public class HouseType {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private String typeName;
    private String remark;
    @TableField(exist = false)
    private Integer houseCount;
}
