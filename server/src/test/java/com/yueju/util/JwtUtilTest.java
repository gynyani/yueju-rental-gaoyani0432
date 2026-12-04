/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-12-04
 * JWT 工具单元测试：签发 -> 解析 -> 载荷一致性校验（不依赖数据库 / Redis）
 */
package com.yueju.util;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtUtilTest {

    private static final String SECRET = "yueju-test-secret-key-0123456789abcdefghijklmnopqrstuvwxyz";

    private JwtUtil newUtil() {
        return new JwtUtil(SECRET, 720);
    }

    @Test
    void createAndParse_shouldKeepSubjectRoleAndName() {
        JwtUtil util = newUtil();
        String token = util.createToken(12L, JwtUtil.ROLE_TENANT, "张小满");

        assertNotNull(token);
        Claims claims = util.parse(token);
        assertEquals("12", claims.getSubject());
        assertEquals(JwtUtil.ROLE_TENANT, claims.get("role", String.class));
        assertEquals("张小满", claims.get("name", String.class));
        assertNotNull(claims.getExpiration());
    }

    @Test
    void parse_whenTampered_shouldThrow() {
        JwtUtil util = newUtil();
        String token = util.createToken(1L, JwtUtil.ROLE_ADMIN, "admin");
        String tampered = token + "x";
        assertThrows(Exception.class, () -> util.parse(tampered));
    }

    @Test
    void parse_whenWrongSecret_shouldThrow() {
        String token = newUtil().createToken(1L, JwtUtil.ROLE_TENANT, "u");
        JwtUtil other = new JwtUtil("another-secret-key-9876543210zyxwvutsrqponmlkjihgfedcba", 720);
        assertThrows(Exception.class, () -> other.parse(token));
    }
}
