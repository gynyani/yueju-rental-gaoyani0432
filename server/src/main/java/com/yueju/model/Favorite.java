/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 收藏实体
 */
package com.yueju.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("favorite")
public class Favorite {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long houseId;
    private LocalDateTime createTime;
}
