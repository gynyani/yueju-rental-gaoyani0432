/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 房源评价实体
 */
package com.yueju.model;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class HouseComment {
    private Long id;
    private Long userId;
    private Long houseId;
    private String nickname;
    private String houseTitle;
    private String content;
    private Integer score;
    private Integer isShow;
    private LocalDateTime createTime;
}
