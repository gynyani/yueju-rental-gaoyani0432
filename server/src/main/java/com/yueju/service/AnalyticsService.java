/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 后台数据看板：KPI、订单趋势、区域分布、AI 用量
 */
package com.yueju.service;

import com.yueju.repository.AdminRepository;
import com.yueju.repository.BusinessRepository;
import com.yueju.repository.CatalogRepository;
import com.yueju.repository.HouseRepository;
import com.yueju.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class AnalyticsService {

    private final HouseRepository houseRepository;
    private final BusinessRepository businessRepository;
    private final UserRepository userRepository;
    private final AdminRepository adminRepository;
    private final CatalogRepository catalogRepository;

    public AnalyticsService(HouseRepository houseRepository, BusinessRepository businessRepository,
                            UserRepository userRepository, AdminRepository adminRepository,
                            CatalogRepository catalogRepository) {
        this.houseRepository = houseRepository;
        this.businessRepository = businessRepository;
        this.userRepository = userRepository;
        this.adminRepository = adminRepository;
        this.catalogRepository = catalogRepository;
    }

    public Map<String, Object> overview() {
        Map<String, Object> result = new LinkedHashMap<>();

        Map<String, Object> kpi = new LinkedHashMap<>();
        kpi.put("houseTotal", houseRepository.countAll());
        kpi.put("houseOnline", houseRepository.countOnline());
        kpi.put("userTotal", userRepository.countTenants());
        kpi.put("orderTotal", businessRepository.countOrders());
        kpi.put("signedAmount", businessRepository.sumSignedAmount());
        kpi.put("pendingViewings", businessRepository.countPendingViewings());
        kpi.put("avgRent", houseRepository.avgRent());
        kpi.put("commentTotal", businessRepository.countComments());
        kpi.put("favoriteTotal", businessRepository.totalFavorites());
        kpi.put("aiRuns", adminRepository.pageAiRuns(null, 1, 1).getTotal());
        kpi.put("communityTotal", catalogRepository.countCommunities());
        kpi.put("agentTotal", catalogRepository.countAgents());
        kpi.put("articleTotal", catalogRepository.countArticles());
        result.put("kpi", kpi);

        List<Map<String, Object>> trend = mergeTrend(adminRepository.orderTrend(), "orders");
        mergeSeries(trend, adminRepository.viewingTrend(), "viewings");
        result.put("orderTrend", trend);
        result.put("districtDistribution", houseRepository.districtDistribution());
        result.put("layoutDistribution", houseRepository.layoutDistribution());
        result.put("statusDistribution", mapOrderStatus(adminRepository.orderStatusDistribution()));
        result.put("aiUsage", adminRepository.aiUsage());
        result.put("topHouses", adminRepository.topHouses());

        Map<String, Object> market = catalogRepository.marketOverview();
        result.put("marketTrend", market.get("months"));
        result.put("districtMarket", market.get("districts"));
        return result;
    }

    private List<Map<String, Object>> mergeTrend(List<Map<String, Object>> raw, String key) {
        Map<String, Map<String, Object>> merged = new TreeMap<>();
        for (Map<String, Object> row : raw) {
            String day = String.valueOf(row.get("day"));
            Map<String, Object> item = merged.computeIfAbsent(day, k -> {
                Map<String, Object> newItem = new LinkedHashMap<>();
                newItem.put("date", k);
                newItem.put("orders", 0);
                newItem.put("viewings", 0);
                return newItem;
            });
            item.put(key, row.get(key));
        }
        return new ArrayList<>(merged.values());
    }

    private void mergeSeries(List<Map<String, Object>> target, List<Map<String, Object>> raw, String key) {
        Map<String, Map<String, Object>> byDate = new LinkedHashMap<>();
        for (Map<String, Object> item : target) {
            byDate.put(String.valueOf(item.get("date")), item);
        }
        for (Map<String, Object> row : raw) {
            String day = String.valueOf(row.get("day"));
            Map<String, Object> item = byDate.computeIfAbsent(day, k -> {
                Map<String, Object> newItem = new LinkedHashMap<>();
                newItem.put("date", k);
                newItem.put("orders", 0);
                newItem.put("viewings", 0);
                return newItem;
            });
            item.put(key, row.get(key));
        }
        target.clear();
        target.addAll(byDate.values());
        target.sort((a, b) -> String.valueOf(a.get("date")).compareTo(String.valueOf(b.get("date"))));
    }

    private List<Map<String, Object>> mapOrderStatus(List<Map<String, Object>> raw) {
        String[] labels = {"", "待确认", "已确认", "已签约", "已完成", "已取消"};
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : raw) {
            int status = Integer.parseInt(String.valueOf(row.get("name")));
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", status >= 1 && status <= 5 ? labels[status] : "其他");
            item.put("value", row.get("value"));
            result.add(item);
        }
        return result;
    }
}
