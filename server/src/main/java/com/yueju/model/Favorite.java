/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 收藏实体
 */
package com.yueju.model;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Favorite {
    private Long id;
    private Long userId;
    private Long houseId;
    private LocalDateTime createTime;
}
