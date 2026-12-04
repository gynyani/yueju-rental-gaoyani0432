/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-12-04
 * 轮播图服务：MyBatis-Plus 查询 + Redis 缓存，按城市返回启用中的 Banner
 */
package com.yueju.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.yueju.mapper.BannerMapper;
import com.yueju.model.Banner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BannerService {

    private final BannerMapper bannerMapper;
    private final RedisCacheService cache;

    @Value("${yueju.cache.city-ttl-minutes:30}")
    private long ttlMinutes;

    public BannerService(BannerMapper bannerMapper, RedisCacheService cache) {
        this.bannerMapper = bannerMapper;
        this.cache = cache;
    }

    public List<Banner> list(String city) {
        String key = "banners:" + (city == null || city.isBlank() ? "all" : city);
        List<Banner> cached = cache.get(key, new TypeReference<List<Banner>>() { });
        if (cached != null) {
            return cached;
        }
        List<Banner> banners = bannerMapper.selectEnabled(city);
        cache.put(key, banners, ttlMinutes);
        return banners;
    }
}
