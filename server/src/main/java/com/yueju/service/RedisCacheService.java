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
// 【答辩 Q1｜Redis 在这项目里到底干什么、挂了为什么还能跑】
// 一句话：它只是“可选加速层”，专缓存城市列表、城市详情、首页聚合、轮播图这些读多写少的数据。
// 关键设计：这里每个方法自己 try-catch，Redis 连不上就返回 null 或干脆不做事，上层拿到 null 自动去查数据库。
//           所以 Redis 挂了业务照跑，代价只是每次都回源查库：最坏多等 2.5 秒（spring.redis.timeout=2500ms），连接被拒时通常立刻失败。
// 另外两点撑住“挂了不影响”：登录态用 JWT 不查 Redis；Redis 里没有唯一数据源，也没拿它做分布式锁。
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

    // 【答辩 Q1】读缓存：命中就反序列化返回；未命中、或者 Redis 报错，都统一 return null。
    // 这个 null 不是 bug，是给上层的“降级信号”——调用方看到 null 就去查库，再 put 回填。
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

    // 【答辩 Q1】写缓存失败只打 debug 日志、不往外抛：缓存没写进去顶多下次再查一遍库，
    // 不能因为“缓存写失败”让用户的正常请求失败，这就是把 Redis 当“加速层”而不是“依赖”。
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
