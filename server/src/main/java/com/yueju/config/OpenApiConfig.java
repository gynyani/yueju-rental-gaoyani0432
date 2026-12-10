/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-12-08
 * 接口文档配置：springdoc + Swagger UI，答辩时直接在浏览器里点接口做测试
 * 访问地址：http://localhost:8080/api/swagger-ui/index.html
 */
package com.yueju.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String SECURITY_NAME = "bearerAuth";

    @Bean
    public OpenAPI yuejuOpenAPI() {
        return new OpenAPI()
                // 文档抬头：标题、版本、说明
                .info(new Info()
                        .title("悦居·全国租房平台 接口文档")
                        .version("3.0.0")
                        .description("Spring Boot 2.6 + JdbcTemplate + MyBatis-Plus + Redis + JWT。"
                                + "需要登录的接口请先调 /auth/login 拿到 token，"
                                + "再点右上角 Authorize 填 token（不用自己写 Bearer 前缀）。"))
                // 在页面上加一个 Authorize 按钮，类型 Bearer，填进去的 token 会自动加到每个请求头
                .components(new Components().addSecuritySchemes(SECURITY_NAME,
                        new SecurityScheme()
                                .name(SECURITY_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_NAME));
    }
}