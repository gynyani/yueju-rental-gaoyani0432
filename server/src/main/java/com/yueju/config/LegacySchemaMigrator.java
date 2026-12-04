/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
 * 兼容旧库：schema.sql 使用 CREATE TABLE IF NOT EXISTS，已有库不会自动补新列，这里按列补齐。
 */
package com.yueju.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Order(0)
public class LegacySchemaMigrator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(LegacySchemaMigrator.class);

    private static final String[][] COLUMNS = {
            {"house", "community_id", "BIGINT"},
            {"house", "agent_id", "BIGINT"},
            {"house", "elevator", "TINYINT DEFAULT 1"},
            {"house", "view_count", "INT DEFAULT 0"},
            {"house", "available_date", "DATE"},
            {"house", "city_code", "VARCHAR(20) DEFAULT 'dalian'"},
            {"community", "city_code", "VARCHAR(20) DEFAULT 'dalian'"},
            {"agent", "city_code", "VARCHAR(20) DEFAULT 'dalian'"},
            {"article", "city_code", "VARCHAR(20) DEFAULT 'dalian'"},
            {"poi", "city_code", "VARCHAR(20) DEFAULT 'dalian'"},
            {"market_stat", "city_code", "VARCHAR(20) DEFAULT 'dalian'"}
    };

    private final JdbcTemplate jdbcTemplate;

    public LegacySchemaMigrator(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        for (String[] column : COLUMNS) {
            try {
                jdbcTemplate.execute("ALTER TABLE " + column[0] + " ADD COLUMN " + column[1] + " " + column[2]);
                log.info("旧库补列：{}.{}", column[0], column[1]);
            } catch (Exception ex) {
                log.debug("列 {}.{} 已存在或无需补齐：{}", column[0], column[1], ex.getMessage());
            }
        }
        for (String table : new String[]{"house", "community", "agent", "article", "poi", "market_stat"}) {
            try {
                jdbcTemplate.update("UPDATE " + table + " SET city_code = 'dalian' WHERE city_code IS NULL");
            } catch (Exception ex) {
                log.debug("初始化 {} 的 city_code 失败：{}", table, ex.getMessage());
            }
        }
    }
}
