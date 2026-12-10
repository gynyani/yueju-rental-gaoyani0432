/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 门户接口：首页、列表、详情、筛选元数据
 */
package com.yueju.controller;

import com.yueju.common.PageResult;
import com.yueju.common.Result;
import com.yueju.model.City;
import com.yueju.model.House;
import com.yueju.model.HouseComment;
import com.yueju.repository.CatalogRepository;
import com.yueju.service.BannerService;
import com.yueju.service.CityService;
import com.yueju.service.HouseService;
import com.yueju.service.RedisCacheService;
import com.yueju.util.JwtUtil;
import io.jsonwebtoken.Claims;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/portal")
public class PortalController {

    private final HouseService houseService;
    private final CatalogRepository catalogRepository;
    private final CityService cityService;
    private final BannerService bannerService;
    private final RedisCacheService cache;
    private final JwtUtil jwtUtil;

    @Value("${yueju.cache.home-ttl-minutes:5}")
    private long homeTtlMinutes;

    public PortalController(HouseService houseService, CatalogRepository catalogRepository,
                            CityService cityService, BannerService bannerService,
                            RedisCacheService cache, JwtUtil jwtUtil) {
        this.houseService = houseService;
        this.catalogRepository = catalogRepository;
        this.cityService = cityService;
        this.bannerService = bannerService;
        this.cache = cache;
        this.jwtUtil = jwtUtil;
    }

    @GetMapping("/home")
    public Result<Map<String, Object>> home(@RequestParam(defaultValue = "dalian") String city) {
        // 【答辩 Q1｜首页缓存 5 分钟，能现场演示】第二次刷新会命中 if，返回时把 cache 字段标成 HIT；
        // 第一次（或 Redis 挂掉）走下面查库聚合，最后标 MISS 再 put。
        // 演示方法：连刷两次首页，看返回 JSON 里 cache 从 MISS 变 HIT。
        Map<String, Object> cached = cache.get("home:" + city, Map.class);
        if (cached != null) {
            cached.put("cache", "HIT");
            return Result.ok(cached);
        }
        Map<String, Object> data = houseService.homeData(city);
        City cityInfo = cityService.card(city);
        data.put("city", cityInfo);
        data.put("banners", bannerService.list(city));
        data.put("cities", cityService.listPayload().get("hot"));
        data.put("communities", catalogRepository.featuredCommunities(6, city));
        data.put("articles", catalogRepository.latestArticles(3, city));
        Map<String, Object> market = catalogRepository.marketOverview(city);
        @SuppressWarnings("unchecked")
        java.util.List<Map<String, Object>> districts = (java.util.List<Map<String, Object>>) market.get("districts");
        data.put("marketTop", districts.subList(0, Math.min(4, districts.size())));
        data.put("market", market.get("city"));
        Map<String, Object> stats = new LinkedHashMap<>();
        @SuppressWarnings("unchecked")
        Map<String, Object> baseStats = (Map<String, Object>) data.get("stats");
        stats.putAll(baseStats);
        stats.put("cityCount", cityService.listPayload().get("total"));
        stats.put("communities", catalogRepository.countCommunities(city));
        stats.put("agents", catalogRepository.countAgents(city));
        stats.put("articles", catalogRepository.countArticles(city));
        stats.put("aiFeatures", 5);
        data.put("stats", stats);
        data.put("cache", "MISS");
        cache.put("home:" + city, data, homeTtlMinutes);
        return Result.ok(data);
    }

    @GetMapping("/banners")
    public Result<List<com.yueju.model.Banner>> banners(@RequestParam(required = false) String city) {
        return Result.ok(bannerService.list(city));
    }

    @GetMapping("/cities")
    public Result<Map<String, Object>> cities() {
        return Result.ok(cityService.listPayload());
    }

    @GetMapping("/cities/{code}")
    public Result<Map<String, Object>> city(@PathVariable String code) {
        return Result.ok(cityService.detail(code));
    }

    @GetMapping("/cities/{code}/districts")
    public Result<List<Map<String, Object>>> cityDistricts(@PathVariable String code) {
        cityService.card(code);
        return Result.ok(cityService.districtStats(code));
    }

    // 【答辩 Q2｜房源列表的总入口】
    // 16 个参数 = 13 个筛选项（城市、关键词、区域、室数、租金下限/上限、地铁、标签、房型、小区、朝向、装修、电梯）
    // + 3 个控制参数（sort 排序、pageNum 页码、pageSize 每页条数），默认值 default / 1 / 9。
    // 前端没选的那项传过来就是 null，后端自然跳过，所以不用为每种筛选组合作 if-else。
    @GetMapping("/houses")
    public Result<PageResult<House>> houses(@RequestParam(required = false) String city,
                                            @RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) String district,
                                            @RequestParam(required = false) Integer roomCount,
                                            @RequestParam(required = false) Integer minRent,
                                            @RequestParam(required = false) Integer maxRent,
                                            @RequestParam(required = false) String metro,
                                            @RequestParam(required = false) String tag,
                                            @RequestParam(required = false) Long typeId,
                                            @RequestParam(required = false) Long communityId,
                                            @RequestParam(required = false) String orientation,
                                            @RequestParam(required = false) String decoration,
                                            @RequestParam(required = false) Integer elevator,
                                            @RequestParam(defaultValue = "default") String sort,
                                            @RequestParam(defaultValue = "1") long pageNum,
                                            @RequestParam(defaultValue = "9") long pageSize) {
        return Result.ok(houseService.portalPage(city, keyword, district, roomCount, minRent, maxRent,
                metro, tag, typeId, communityId, orientation, decoration, elevator, sort, pageNum, pageSize));
    }

    @GetMapping("/houses/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id, HttpServletRequest request) {
        Long userId = optionalUserId(request);
        return Result.ok(houseService.portalDetail(id, userId));
    }

    @GetMapping("/houses/{id}/comments")
    public Result<List<HouseComment>> comments(@PathVariable Long id) {
        Map<String, Object> detail = houseService.detail(id, null);
        @SuppressWarnings("unchecked")
        List<HouseComment> comments = (List<HouseComment>) detail.get("comments");
        return Result.ok(comments);
    }

    @GetMapping("/meta")
    public Result<Map<String, Object>> meta(@RequestParam(defaultValue = "dalian") String city) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("city", cityService.card(city));
        result.put("districts", cityService.districtStats(city));
        result.put("types", houseService.listTypes());
        result.put("filters", houseService.filterOptions(city));
        return Result.ok(result);
    }

    private Long optionalUserId(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            return null;
        }
        try {
            Claims claims = jwtUtil.parse(header.substring(7).trim());
            if (JwtUtil.ROLE_TENANT.equals(claims.get("role", String.class))) {
                return Long.valueOf(claims.getSubject());
            }
        } catch (Exception ignored) {
            return null;
        }
        return null;
    }
}
