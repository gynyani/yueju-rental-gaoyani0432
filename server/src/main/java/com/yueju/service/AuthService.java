/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 认证服务：登录、注册、资料与密码
 */
package com.yueju.service;

import com.yueju.common.BusinessException;
import com.yueju.dto.LoginRequest;
import com.yueju.dto.PasswordRequest;
import com.yueju.dto.ProfileRequest;
import com.yueju.dto.RegisterRequest;
import com.yueju.model.Admin;
import com.yueju.model.TenantUser;
import com.yueju.repository.UserRepository;
import com.yueju.util.JwtUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final CaptchaService captchaService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil, CaptchaService captchaService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.captchaService = captchaService;
    }

    public Map<String, Object> login(LoginRequest request) {
        String role = request.getRole() == null ? JwtUtil.ROLE_TENANT : request.getRole().toLowerCase();
        if (JwtUtil.ROLE_ADMIN.equals(role)) {
            Admin admin = userRepository.findAdminByUsername(request.getUsername());
            if (admin == null || !passwordEncoder.matches(request.getPassword(), admin.getPassword())) {
                throw new BusinessException("管理员账号或密码错误");
            }
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("token", jwtUtil.createToken(admin.getId(), JwtUtil.ROLE_ADMIN, admin.getRealName()));
            result.put("role", JwtUtil.ROLE_ADMIN);
            result.put("name", admin.getRealName());
            result.put("user", admin);
            return result;
        }

        TenantUser user = userRepository.findTenantByUsername(request.getUsername());
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException(403, "账号已被禁用，请联系管理员");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", jwtUtil.createToken(user.getId(), JwtUtil.ROLE_TENANT,
                user.getNickname() == null ? user.getUsername() : user.getNickname()));
        result.put("role", JwtUtil.ROLE_TENANT);
        result.put("name", user.getNickname());
        result.put("user", user);
        return result;
    }

    public Map<String, Object> register(RegisterRequest request) {
        captchaService.verify(request.getCaptchaId(), request.getCaptchaCode());
        if (userRepository.findTenantByUsername(request.getUsername()) != null) {
            throw new BusinessException("用户名已被占用，换一个试试");
        }
        TenantUser user = new TenantUser();
        user.setUsername(request.getUsername().trim());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setNickname(request.getNickname().trim());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setAvatar("");
        user.setStatus(1);
        Long id = userRepository.insertTenant(user);
        user.setId(id);
        user.setPassword(null);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", jwtUtil.createToken(id, JwtUtil.ROLE_TENANT, user.getNickname()));
        result.put("role", JwtUtil.ROLE_TENANT);
        result.put("name", user.getNickname());
        result.put("user", user);
        return result;
    }

    public TenantUser me(Long userId) {
        TenantUser user = userRepository.findTenantById(userId);
        if (user == null) {
            throw new BusinessException(401, "账号不存在");
        }
        user.setPassword(null);
        return user;
    }

    public TenantUser updateProfile(Long userId, ProfileRequest request) {
        TenantUser user = me(userId);
        user.setNickname(request.getNickname());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setAvatar(request.getAvatar() == null ? user.getAvatar() : request.getAvatar());
        userRepository.updateProfile(userId, user);
        return me(userId);
    }

    public void changePassword(Long userId, String role, PasswordRequest request) {
        if (JwtUtil.ROLE_ADMIN.equals(role)) {
            Admin admin = userRepository.findAdminByUsername("admin");
            if (admin == null || !passwordEncoder.matches(request.getOldPassword(), admin.getPassword())) {
                throw new BusinessException("原密码不正确");
            }
            userRepository.updateAdminPassword(admin.getId(), passwordEncoder.encode(request.getNewPassword()));
            return;
        }
        TenantUser user = me(userId);
        if (!passwordEncoder.matches(request.getOldPassword(), userRepository.findTenantById(userId).getPassword())) {
            throw new BusinessException("原密码不正确");
        }
        userRepository.updatePassword(userId, passwordEncoder.encode(request.getNewPassword()));
    }
}
