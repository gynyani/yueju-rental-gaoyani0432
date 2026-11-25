/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 生成主键读取工具：H2 在 RETURN_GENERATED_KEYS 时会同时返回默认时间列
 */
package com.yueju.util;

import org.springframework.jdbc.support.KeyHolder;

import java.util.Map;

public final class JdbcKeyUtil {

    private JdbcKeyUtil() {
    }

    public static Long id(KeyHolder keyHolder) {
        if (keyHolder == null || keyHolder.getKeys() == null || keyHolder.getKeys().isEmpty()) {
            return null;
        }
        Map<String, Object> keys = keyHolder.getKeys();
        Object value = keys.get("ID");
        if (value == null) {
            value = keys.get("id");
        }
        if (value == null) {
            for (Object candidate : keys.values()) {
                if (candidate instanceof Number) {
                    value = candidate;
                    break;
                }
            }
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        return value == null ? null : Long.valueOf(String.valueOf(value));
    }
}
