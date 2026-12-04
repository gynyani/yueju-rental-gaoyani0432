/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
 * 悦居 · 全国租房平台后端启动类（JdbcTemplate + MyBatis-Plus + Redis）
 */
package com.yueju;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.yueju.mapper")
public class YuejuApplication {

    public static void main(String[] args) {
        SpringApplication.run(YuejuApplication.class, args);
    }
}
