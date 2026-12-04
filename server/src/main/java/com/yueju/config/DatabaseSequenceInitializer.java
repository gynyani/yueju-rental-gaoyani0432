/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 启动时校正自增序列：data.sql 会在每次启动重跑，固定 RESTART 值会与历史数据冲突。
 * 这里在种子数据写入完成后，把每张表的序列推进到 MAX(id)+1。
 */
package com.yueju.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Component
@Order(2)
public class DatabaseSequenceInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseSequenceInitializer.class);

    private static final List<String> TABLES = Arrays.asList(
            "city", "admin", "tenant_user", "house_type", "house", "favorite",
            "viewing_appointment", "rent_order", "house_comment", "rental_demand",
            "operation_log", "ai_run", "ai_knowledge_chunk", "ai_contract_review", "poi",
            "community", "agent", "article", "market_stat", "banner"
    );

    private final JdbcTemplate jdbcTemplate;
    private final javax.sql.DataSource dataSource;

    public DatabaseSequenceInitializer(JdbcTemplate jdbcTemplate, javax.sql.DataSource dataSource) {
        this.jdbcTemplate = jdbcTemplate;
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        boolean mysql;
        try (java.sql.Connection connection = dataSource.getConnection()) {
            mysql = connection.getMetaData().getDatabaseProductName().toLowerCase().contains("mysql");
        } catch (Exception ex) {
            mysql = false;
        }
        for (String table : TABLES) {
            try {
                Long max = jdbcTemplate.queryForObject(
                        "SELECT COALESCE(MAX(id), 0) FROM " + table, Long.class);
                long next = (max == null ? 0L : max) + 1L;
                if (mysql) {
                    jdbcTemplate.execute("ALTER TABLE " + table + " AUTO_INCREMENT = " + next);
                } else {
                    jdbcTemplate.execute("ALTER TABLE " + table + " ALTER COLUMN id RESTART WITH " + next);
                }
            } catch (Exception ex) {
                log.warn("校正表 {} 的自增序列失败: {}", table, ex.getMessage());
            }
        }
        log.info("已校正 {} 张表的自增序列，避免种子数据与运行数据主键冲突", TABLES.size());
    }
}
