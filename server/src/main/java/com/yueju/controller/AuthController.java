/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 认证接口：验证码、登录、注册、个人资料
 */
package com.yueju.controller;

import com.yueju.common.Result;
import com.yueju.config.AuthInterceptor;
import com.yueju.dto.LoginRequest;
import com.yueju.dto.PasswordRequest;
import com.yueju.dto.ProfileRequest;
import com.yueju.dto.RegisterRequest;
import com.yueju.model.TenantUser;
import com.yueju.service.AuthService;
import com.yueju.service.CaptchaService;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    private final CaptchaService captchaService;

    public AuthController(AuthService authService, CaptchaService captchaService) {
        this.authService = authService;
        this.captchaService = captchaService;
    }

    @GetMapping("/captcha")
    public Result<Map<String, Object>> captcha() {
        return Result.ok(captchaService.issue());
    }

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok("登录成功", authService.login(request));
    }

    @PostMapping("/register")
    public Result<Map<String, Object>> register(@Valid @RequestBody RegisterRequest request) {
        return Result.ok("注册成功", authService.register(request));
    }

    @GetMapping("/me")
    public Result<TenantUser> me(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long userId) {
        return Result.ok(authService.me(userId));
    }

    @PutMapping("/profile")
    public Result<TenantUser> updateProfile(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long userId,
                                            @Valid @RequestBody ProfileRequest request) {
        return Result.ok("资料已更新", authService.updateProfile(userId, request));
    }

    @PutMapping("/password")
    public Result<String> changePassword(@RequestAttribute(name = AuthInterceptor.ATTR_ID) Long userId,
                                         @RequestAttribute(name = AuthInterceptor.ATTR_ROLE) String role,
                                         @Valid @RequestBody PasswordRequest request) {
        authService.changePassword(userId, role, request);
        return Result.ok("密码已修改，请重新登录", "ok");
    }

    @PostMapping("/logout")
    public Result<String> logout() {
        return Result.ok("已退出登录", "ok");
    }
}
