/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 注册请求（含图形验证码）
 */
package com.yueju.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

@Data
public class RegisterRequest {
    @NotBlank(message = "请输入用户名")
    @Pattern(regexp = "^[A-Za-z0-9_]{4,20}$", message = "用户名为 4-20 位字母、数字或下划线")
    private String username;

    @NotBlank(message = "请输入密码")
    @Size(min = 6, max = 20, message = "密码长度为 6-20 位")
    private String password;

    @NotBlank(message = "请输入昵称")
    @Size(max = 20, message = "昵称最多 20 个字")
    private String nickname;

    private String email;

    @NotBlank(message = "请输入手机号")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "请输入 11 位手机号")
    private String phone;

    @NotBlank(message = "请先获取验证码")
    private String captchaId;

    @NotBlank(message = "请输入验证码")
    private String captchaCode;
}
