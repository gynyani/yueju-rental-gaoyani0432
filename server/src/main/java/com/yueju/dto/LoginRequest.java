/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 登录请求
 */
package com.yueju.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
public class LoginRequest {
    @NotBlank(message = "请输入用户名")
    private String username;
    @NotBlank(message = "请输入密码")
    private String password;
    private String role = "tenant";
}
