/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
 * Redis 缓存服务：城市列表、首页聚合、城市详情统一走 StringRedisTemplate，
 * Redis 不可用时自动降级为数据库直查，不影响答辩演示。
 */
package com.yueju.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class RedisCacheService {

    private static final Logger log = LoggerFactory.getLogger(RedisCacheService.class);
    private static final String PREFIX = "yueju:cache:";
    private static final String STAT_PREFIX = "yueju:stats:";

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    public RedisCacheService(StringRedisTemplate redis, ObjectMapper objectMapper) {
        this.redis = redis;
        this.objectMapper = objectMapper;
    }

    public <T> T get(String key, Class<T> type) {
        try {
            String json = redis.opsForValue().get(PREFIX + key);
            if (json == null || json.isBlank()) {
                increment("miss");
                return null;
            }
            increment("hit");
            return objectMapper.readValue(json, type);
        } catch (Exception ex) {
            increment("error");
            log.debug("Redis 读取失败，降级查库: {}", ex.getMessage());
            return null;
        }
    }

    public <T> T get(String key, TypeReference<T> type) {
        try {
            String json = redis.opsForValue().get(PREFIX + key);
            if (json == null || json.isBlank()) {
                increment("miss");
                return null;
            }
            increment("hit");
            return objectMapper.readValue(json, type);
        } catch (Exception ex) {
            increment("error");
            log.debug("Redis 读取失败，降级查库: {}", ex.getMessage());
            return null;
        }
    }

    public void put(String key, Object value, long minutes) {
        try {
            redis.opsForValue().set(PREFIX + key, objectMapper.writeValueAsString(value),
                    Duration.ofMinutes(Math.max(1, minutes)));
            increment("set");
        } catch (Exception ex) {
            increment("error");
            log.debug("Redis 写入失败: {}", ex.getMessage());
        }
    }

    public void evict(String key) {
        try {
            redis.delete(PREFIX + key);
        } catch (Exception ignored) {
            // 缓存删除失败不影响业务
        }
    }

    public long evictPattern(String pattern) {
        try {
            java.util.Set<String> keys = redis.keys(PREFIX + pattern);
            if (keys == null || keys.isEmpty()) {
                return 0;
            }
            Long removed = redis.delete(keys);
            return removed == null ? 0 : removed;
        } catch (Exception ex) {
            log.debug("Redis 按前缀删除失败: {}", ex.getMessage());
            return 0;
        }
    }

    public Map<String, Object> stats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        for (String name : new String[]{"hit", "miss", "set", "error"}) {
            stats.put(name, readStat(name));
        }
        long hit = ((Number) stats.get("hit")).longValue();
        long miss = ((Number) stats.get("miss")).longValue();
        long total = hit + miss;
        stats.put("hitRate", total == 0 ? 0 : Math.round(hit * 1000.0 / total) / 10.0);
        stats.put("available", ping());
        return stats;
    }

    public boolean ping() {
        try (org.springframework.data.redis.connection.RedisConnection connection =
                     redis.getConnectionFactory().getConnection()) {
            String pong = connection.ping();
            return "PONG".equalsIgnoreCase(pong);
        } catch (Exception ex) {
            return false;
        }
    }

    private void increment(String name) {
        try {
            redis.opsForValue().increment(STAT_PREFIX + name);
        } catch (Exception ignored) {
            // 统计失败不抛异常
        }
    }

    private long readStat(String name) {
        try {
            String value = redis.opsForValue().get(STAT_PREFIX + name);
            return value == null ? 0 : Long.parseLong(value);
        } catch (Exception ex) {
            return 0;
        }
    }
}
