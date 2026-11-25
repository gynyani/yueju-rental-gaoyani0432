/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 */
package com.yueju.dto;

import lombok.Data;

import javax.validation.constraints.Email;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

@Data
public class ProfileRequest {
    @Size(min = 1, max = 20, message = "昵称长度为 1-20 个字")
    private String nickname;
    @Email(message = "邮箱格式不正确")
    private String email;
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "请输入 11 位手机号")
    private String phone;
    private String avatar;
}
