/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 账号数据访问：管理员与租客
 */
package com.yueju.repository;

import com.yueju.common.PageResult;
import com.yueju.model.Admin;
import com.yueju.model.TenantUser;
import com.yueju.util.JdbcKeyUtil;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class UserRepository {

    private static final RowMapper<TenantUser> USER_MAPPER = new BeanPropertyRowMapper<>(TenantUser.class);
    private static final RowMapper<Admin> ADMIN_MAPPER = new BeanPropertyRowMapper<>(Admin.class);

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    public UserRepository(JdbcTemplate jdbc, NamedParameterJdbcTemplate namedJdbc) {
        this.jdbc = jdbc;
        this.namedJdbc = namedJdbc;
    }

    public TenantUser findTenantByUsername(String username) {
        List<TenantUser> list = jdbc.query("SELECT * FROM tenant_user WHERE username = ?", USER_MAPPER, username);
        return list.isEmpty() ? null : list.get(0);
    }

    public TenantUser findTenantById(Long id) {
        List<TenantUser> list = jdbc.query("SELECT * FROM tenant_user WHERE id = ?", USER_MAPPER, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public Long insertTenant(TenantUser user) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO tenant_user (username,password,nickname,email,phone,avatar,status) VALUES (?,?,?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPassword());
            ps.setString(3, user.getNickname());
            ps.setString(4, user.getEmail());
            ps.setString(5, user.getPhone());
            ps.setString(6, user.getAvatar() == null ? "" : user.getAvatar());
            ps.setInt(7, user.getStatus() == null ? 1 : user.getStatus());
            return ps;
        }, keyHolder);
        return JdbcKeyUtil.id(keyHolder);
    }

    public void updateProfile(Long id, TenantUser user) {
        jdbc.update("UPDATE tenant_user SET nickname=?, email=?, phone=?, avatar=? WHERE id=?",
                user.getNickname(), user.getEmail(), user.getPhone(), user.getAvatar(), id);
    }

    public void updatePassword(Long id, String password) {
        jdbc.update("UPDATE tenant_user SET password=? WHERE id=?", password, id);
    }

    public void updateStatus(Long id, Integer status) {
        jdbc.update("UPDATE tenant_user SET status=? WHERE id=?", status, id);
    }

    public void deleteTenant(Long id) {
        jdbc.update("DELETE FROM tenant_user WHERE id=?", id);
    }

    public PageResult<TenantUser> pageTenants(String keyword, Integer status, long pageNum, long pageSize) {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        Map<String, Object> params = new LinkedHashMap<>();
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (username LIKE :kw OR nickname LIKE :kw OR phone LIKE :kw) ");
            params.put("kw", "%" + keyword.trim() + "%");
        }
        if (status != null) {
            where.append(" AND status = :status ");
            params.put("status", status);
        }
        Long total = namedJdbc.queryForObject("SELECT COUNT(1) FROM tenant_user" + where, params, Long.class);
        params.put("limit", (int) Math.min(pageSize, 100));
        params.put("offset", (int) Math.max(0, (pageNum - 1) * pageSize));
        List<TenantUser> list = namedJdbc.query("SELECT * FROM tenant_user" + where
                + " ORDER BY id DESC LIMIT :limit OFFSET :offset", params, USER_MAPPER);
        return new PageResult<>(total, pageNum, pageSize, list);
    }

    public Admin findAdminByUsername(String username) {
        List<Admin> list = jdbc.query("SELECT * FROM admin WHERE username = ?", ADMIN_MAPPER, username);
        return list.isEmpty() ? null : list.get(0);
    }

    public void updateAdminPassword(Long id, String password) {
        jdbc.update("UPDATE admin SET password=? WHERE id=?", password, id);
    }

    public long countTenants() {
        Long value = jdbc.queryForObject("SELECT COUNT(1) FROM tenant_user", Long.class);
        return value == null ? 0 : value;
    }
}
