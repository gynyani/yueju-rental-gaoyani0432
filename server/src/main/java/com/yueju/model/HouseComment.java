/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 房源评价实体
 */
package com.yueju.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("house_comment")
public class HouseComment {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long houseId;
    @TableField(exist = false)
    private String nickname;
    @TableField(exist = false)
    private String houseTitle;
    private String content;
    private Integer score;
    private Integer isShow;
    private LocalDateTime createTime;
}
