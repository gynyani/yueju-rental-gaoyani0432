/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * JWT 令牌工具：sub=用户ID，role=admin/tenant
 */
package com.yueju.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtUtil {

    public static final String ROLE_ADMIN = "admin";
    public static final String ROLE_TENANT = "tenant";

    private final SecretKey key;
    private final long expireMinutes;

    public JwtUtil(@Value("${yueju.jwt.secret}") String secret,
                   @Value("${yueju.jwt.expire-minutes:720}") long expireMinutes) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireMinutes = expireMinutes;
    }

    // 【答辩 Q4｜Token 里到底装了什么】
    // sub = 用户 ID，claim role = tenant/admin，claim name = 昵称，iat 签发时间，exp = 现在 + 720 分钟，HS256 + 服务端密钥签名。
    // Token 里没有密码、服务端也不存 Session：所以服务重启、Redis 挂掉都不影响登录态，这就是“无状态”的好处。
    public String createToken(Long id, String role, String name) {
        Date now = new Date();
        Date expire = new Date(now.getTime() + expireMinutes * 60_000L);
        return Jwts.builder()
                .setSubject(String.valueOf(id))
                .claim("role", role)
                .claim("name", name)
                .setIssuedAt(now)
                .setExpiration(expire)
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public Claims parse(String token) {
        return Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getBody();
    }
}
