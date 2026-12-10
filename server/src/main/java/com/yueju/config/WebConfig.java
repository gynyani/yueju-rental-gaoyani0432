/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * Web 配置：拦截器、跨域、上传目录映射
 */
package com.yueju.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;

    @Value("${yueju.upload-dir:./uploads}")
    private String uploadDir;

    public WebConfig(AuthInterceptor authInterceptor) {
        this.authInterceptor = authInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns(
                        "/admin/**",
                        "/favorites/**",
                        "/viewings/**",
                        "/orders/**",
                        "/demands/**",
                        "/comments/**",
                        "/users/**",
                        "/auth/me",
                        "/auth/profile",
                        "/auth/password")
                .excludePathPatterns("/auth/login", "/auth/register", "/auth/captcha");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .maxAge(3600);
    }

    @Override
    // 【答辩 Q5｜为什么记录里存了 URL，页面就能再次显示这张图】
    // 把访问路径 /uploads/** 映射到磁盘上的 uploads 目录：浏览器请求 /api/uploads/xxx.jpg 时，
    // Spring 直接读盘把文件返回，不经过任何 Controller。所以“记录里有 URL + 磁盘上文件还在”就能一直显示。
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path absolute = Paths.get(uploadDir).toAbsolutePath().normalize();
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(absolute.toUri().toString());
    }
}
