/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * JWT 拦截器：后台接口只允许管理员，租客接口只允许租客
 */
package com.yueju.config;

import com.yueju.common.BusinessException;
import com.yueju.util.JwtUtil;
import io.jsonwebtoken.Claims;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String ATTR_ID = "authId";
    public static final String ATTR_ROLE = "authRole";
    public static final String ATTR_NAME = "authName";

    private final JwtUtil jwtUtil;

    public AuthInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    // 【答辩 Q4｜每个请求是怎么被验的，四步走完】
    // 1) 取请求头 Authorization，必须以 "Bearer " 开头，否则 401；
    // 2) jwtUtil.parse 验签 + 验过期，签名不对或过期都 401；
    // 3) 按路径前缀定角色：/admin 开头必须是 admin，其它受保护路径必须是 tenant，不符 403；
    // 4) 把 userId / role / name 塞进 request attribute，Controller 用 @RequestAttribute 取。
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod()) || !(handler instanceof HandlerMethod)) {
            return true;
        }
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new BusinessException(401, "未登录，请在请求头携带 Authorization: Bearer <token>");
        }
        Claims claims;
        try {
            claims = jwtUtil.parse(header.substring(7).trim());
        } catch (Exception ex) {
            throw new BusinessException(401, "登录状态已失效，请重新登录");
        }
        String role = claims.get("role", String.class);
        String servletPath = request.getServletPath();
        String required = servletPath.startsWith("/admin") ? JwtUtil.ROLE_ADMIN : JwtUtil.ROLE_TENANT;
        if (!required.equals(role)) {
            throw new BusinessException(403, required.equals(JwtUtil.ROLE_ADMIN)
                    ? "该接口仅限管理员访问" : "该接口仅限租客访问");
        }
        request.setAttribute(ATTR_ID, Long.valueOf(claims.getSubject()));
        request.setAttribute(ATTR_ROLE, role);
        request.setAttribute(ATTR_NAME, claims.get("name", String.class));
        return true;
    }
}
