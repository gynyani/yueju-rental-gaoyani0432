/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 租客账号实体
 */
package com.yueju.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class TenantUser {
    private Long id;
    private String username;
    @JsonIgnore
    private String password;
    private String nickname;
    private String email;
    private String phone;
    private String avatar;
    private Integer status;
    private LocalDateTime createTime;
}
