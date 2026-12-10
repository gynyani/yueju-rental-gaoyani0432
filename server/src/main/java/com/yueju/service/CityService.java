/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
 * 城市服务：MyBatis-Plus 查询 + Redis 缓存 + 城市详情聚合
 */
package com.yueju.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.yueju.common.BusinessException;
import com.yueju.mapper.CityMapper;
import com.yueju.model.City;
import com.yueju.repository.CatalogRepository;
import com.yueju.repository.HouseRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CityService {

    private static final List<String> REGION_ORDER = Arrays.asList(
            "华北", "东北", "华东", "华中", "华南", "西南", "西北");

    private final CityMapper cityMapper;
    private final HouseRepository houseRepository;
    private final CatalogRepository catalogRepository;
    private final JdbcTemplate jdbc;
    private final RedisCacheService cache;

    @Value("${yueju.cache.city-ttl-minutes:30}")
    private long cityTtlMinutes;

    public CityService(CityMapper cityMapper, HouseRepository houseRepository,
                       CatalogRepository catalogRepository, JdbcTemplate jdbc,
                       RedisCacheService cache) {
        this.cityMapper = cityMapper;
        this.houseRepository = houseRepository;
        this.catalogRepository = catalogRepository;
        this.jdbc = jdbc;
        this.cache = cache;
    }

    public Map<String, Object> listPayload() {
        // 【答辩 Q1｜缓存的标准用法，就这三行】先查缓存 → 命中直接返回；未命中（或 Redis 挂了）cached 为 null，
        // 往下走 cityMapper 查库、组装、最后 cache.put 回填，key 是 cities:all、有效期 30 分钟。
        // 整段没有“Redis 必须可用”的前提，所以缓存故障只是变慢，不会变成 500。
        Map<String, Object> cached = cache.get("cities:all", new TypeReference<Map<String, Object>>() { });
        if (cached != null) {
            return cached;
        }
        List<City> cities = cityMapper.selectCards();
        cities.forEach(this::fillDistricts);
        Map<String, List<City>> grouped = new LinkedHashMap<>();
        for (String region : REGION_ORDER) {
            grouped.put(region, new ArrayList<>());
        }
        for (City city : cities) {
            grouped.computeIfAbsent(city.getRegion() == null ? "其他" : city.getRegion(),
                    key -> new ArrayList<>()).add(city);
        }
        List<Map<String, Object>> regions = new ArrayList<>();
        for (Map.Entry<String, List<City>> entry : grouped.entrySet()) {
            if (entry.getValue().isEmpty()) {
                continue;
            }
            Map<String, Object> region = new LinkedHashMap<>();
            region.put("name", entry.getKey());
            region.put("cities", entry.getValue());
            regions.add(region);
        }
        List<City> hot = cities.stream().filter(c -> c.getHot() != null && c.getHot() == 1)
                .limit(10).collect(Collectors.toList());

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("cities", cities);
        payload.put("hot", hot);
        payload.put("regions", regions);
        payload.put("total", cities.size());
        payload.put("totalHouses", cities.stream().mapToInt(c -> c.getHouseCount() == null ? 0 : c.getHouseCount()).sum());
        cache.put("cities:all", payload, cityTtlMinutes);
        return payload;
    }

    public City card(String code) {
        City city = cityMapper.selectCardByCode(code);
        if (city == null) {
            throw new BusinessException(404, "城市不存在");
        }
        fillDistricts(city);
        return city;
    }

    public Map<String, Object> detail(String code) {
        Map<String, Object> cached = cache.get("city:" + code, new TypeReference<Map<String, Object>>() { });
        if (cached != null) {
            return cached;
        }
        City city = card(code);
        List<Map<String, Object>> districts = districtStats(code);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("city", city);
        result.put("districts", districts);
        result.put("houses", houseRepository.findByCity(code, 6));
        result.put("communities", catalogRepository.featuredCommunities(6, code));
        result.put("agents", catalogRepository.topAgents(4, code));
        result.put("articles", catalogRepository.latestArticles(3, code));
        result.put("market", catalogRepository.marketOverview(code));
        cache.put("city:" + code, result, cityTtlMinutes);
        return result;
    }

    public List<Map<String, Object>> districtStats(String code) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT district, COUNT(1) AS house_count, COALESCE(AVG(monthly_rent), 0) AS rent_avg, "
                        + "COALESCE(MIN(monthly_rent), 0) AS min_rent FROM house "
                        + "WHERE status = 1 AND city_code = ? GROUP BY district ORDER BY house_count DESC, rent_avg DESC",
                code);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", row.get("district") != null ? row.get("district") : row.get("DISTRICT"));
            item.put("houseCount", toInt(row.get("house_count") != null ? row.get("house_count") : row.get("HOUSE_COUNT")));
            item.put("rentAvg", toInt(row.get("rent_avg") != null ? row.get("rent_avg") : row.get("RENT_AVG")));
            item.put("minRent", toInt(row.get("min_rent") != null ? row.get("min_rent") : row.get("MIN_RENT")));
            result.add(item);
        }
        return result;
    }

    public List<String> districtNames(String code) {
        City city = card(code);
        return city.getDistrictList();
    }

    public void clearAll() {
        cache.evictPattern("cities:*");
        cache.evictPattern("city:*");
        cache.evictPattern("home:*");
    }

    private void fillDistricts(City city) {
        if (city.getDistricts() == null || city.getDistricts().isBlank()) {
            city.setDistrictList(new ArrayList<>());
            return;
        }
        city.setDistrictList(Arrays.stream(city.getDistricts().split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toList()));
    }

    private int toInt(Object value) {
        if (value == null) {
            return 0;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return Integer.parseInt(String.valueOf(value));
    }
}
