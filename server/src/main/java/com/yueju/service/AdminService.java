/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 后台管理服务：租客账号、订单、预约、评论、需求
 */
package com.yueju.service;

import com.yueju.common.BusinessException;
import com.yueju.common.PageResult;
import com.yueju.model.HouseComment;
import com.yueju.model.RentOrder;
import com.yueju.model.RentalDemand;
import com.yueju.model.TenantUser;
import com.yueju.model.Viewing;
import com.yueju.repository.BusinessRepository;
import com.yueju.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletRequest;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final BusinessRepository businessRepository;
    private final PasswordEncoder passwordEncoder;
    private final LogService logService;

    public AdminService(UserRepository userRepository, BusinessRepository businessRepository,
                        PasswordEncoder passwordEncoder, LogService logService) {
        this.userRepository = userRepository;
        this.businessRepository = businessRepository;
        this.passwordEncoder = passwordEncoder;
        this.logService = logService;
    }

    public PageResult<TenantUser> pageUsers(String keyword, Integer status, long pageNum, long pageSize) {
        return userRepository.pageTenants(keyword, status, pageNum, pageSize);
    }

    public TenantUser createUser(TenantUser user, Long adminId, HttpServletRequest request) {
        if (user == null || user.getUsername() == null || user.getUsername().trim().isEmpty()) {
            throw new BusinessException("请填写用户名");
        }
        if (!user.getUsername().matches("^[A-Za-z0-9_]{4,20}$")) {
            throw new BusinessException("用户名为 4-20 位字母、数字或下划线");
        }
        if (userRepository.findTenantByUsername(user.getUsername()) != null) {
            throw new BusinessException("用户名已存在");
        }
        if (user.getNickname() == null || user.getNickname().trim().isEmpty()) {
            throw new BusinessException("请填写昵称");
        }
        String password = user.getPassword() == null || user.getPassword().isBlank() ? "123456" : user.getPassword();
        user.setPassword(passwordEncoder.encode(password));
        if (user.getStatus() == null) {
            user.setStatus(1);
        }
        Long id = userRepository.insertTenant(user);
        user.setId(id);
        user.setPassword(null);
        logService.record(adminId, "租客管理", "新增租客", id, "创建账号：" + user.getUsername(), request);
        return user;
    }

    public TenantUser updateUser(Long id, TenantUser user, Long adminId, HttpServletRequest request) {
        TenantUser existing = userRepository.findTenantById(id);
        if (existing == null) {
            throw new BusinessException(404, "租客不存在");
        }
        if (user.getNickname() != null) {
            existing.setNickname(user.getNickname());
        }
        if (user.getEmail() != null) {
            existing.setEmail(user.getEmail());
        }
        if (user.getPhone() != null) {
            existing.setPhone(user.getPhone());
        }
        if (user.getAvatar() != null) {
            existing.setAvatar(user.getAvatar());
        }
        if (user.getStatus() != null) {
            existing.setStatus(user.getStatus());
        }
        userRepository.updateProfile(id, existing);
        userRepository.updateStatus(id, existing.getStatus());
        if (user.getPassword() != null && !user.getPassword().isBlank()) {
            userRepository.updatePassword(id, passwordEncoder.encode(user.getPassword()));
        }
        existing.setPassword(null);
        logService.record(adminId, "租客管理", "修改租客", id, "更新账号：" + existing.getUsername(), request);
        return existing;
    }

    public void deleteUser(Long id, Long adminId, HttpServletRequest request) {
        TenantUser existing = userRepository.findTenantById(id);
        if (existing == null) {
            throw new BusinessException(404, "租客不存在");
        }
        userRepository.deleteTenant(id);
        logService.record(adminId, "租客管理", "删除租客", id, "删除账号：" + existing.getUsername(), request);
    }

    public void updateUserStatus(Long id, Integer status, Long adminId, HttpServletRequest request) {
        userRepository.updateStatus(id, status);
        logService.record(adminId, "租客管理", status == 1 ? "启用账号" : "禁用账号", id,
                "租客状态变更为 " + status, request);
    }

    public void updateOrderStatus(Long id, Integer status, Long adminId, HttpServletRequest request) {
        if (status == null || status < 1 || status > 5) {
            throw new BusinessException("订单状态不合法");
        }
        businessRepository.updateOrderStatus(id, status);
        logService.record(adminId, "订单管理", "更新订单状态", id, "订单状态变更为 " + status, request);
    }

    public void updateViewingStatus(Long id, Integer status, Long adminId, HttpServletRequest request) {
        if (status == null || status < 1 || status > 4) {
            throw new BusinessException("预约状态不合法");
        }
        businessRepository.updateViewingStatus(id, status);
        logService.record(adminId, "预约管理", "更新预约状态", id, "预约状态变更为 " + status, request);
    }

    public void updateCommentShow(Long id, Integer isShow, Long adminId, HttpServletRequest request) {
        businessRepository.updateCommentShow(id, isShow);
        logService.record(adminId, "评论审核", isShow == 1 ? "展示评论" : "隐藏评论", id,
                "评论展示状态变更为 " + isShow, request);
    }

    public void deleteComment(Long id, Long adminId, HttpServletRequest request) {
        businessRepository.deleteComment(id);
        logService.record(adminId, "评论审核", "删除评论", id, "删除房源评价", request);
    }

    public void updateDemandStatus(Long id, Integer status, Long adminId, HttpServletRequest request) {
        businessRepository.updateDemandStatus(id, status);
        logService.record(adminId, "需求管理", "更新需求状态", id, "需求状态变更为 " + status, request);
    }

    public void deleteDemand(Long id, Long adminId, HttpServletRequest request) {
        businessRepository.deleteDemand(id);
        logService.record(adminId, "需求管理", "删除需求", id, "删除租房需求", request);
    }
}
