/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 */
package com.yueju.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

@Data
public class CommentRequest {
    @NotNull(message = "请选择房源")
    private Long houseId;
    @NotBlank(message = "写点什么吧")
    @Size(min = 5, max = 500, message = "评价长度为 5-500 个字")
    private String content;
    @Min(value = 1, message = "评分 1-5 分")
    @Max(value = 5, message = "评分 1-5 分")
    private Integer score = 5;
}
