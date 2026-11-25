/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 租金估价工具：同区同户型可比房源的区间与偏离度
 */
package com.yueju.ai.agent;

import com.yueju.model.House;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class RentEstimateTool {

    public Map<String, Object> estimate(House target, List<House> candidates) {
        List<Integer> prices = new ArrayList<>();
        for (House house : candidates) {
            if (!house.getId().equals(target.getId())
                    && house.getDistrict().equals(target.getDistrict())
                    && house.getRoomCount() != null
                    && house.getRoomCount().equals(target.getRoomCount())) {
                prices.add(house.getMonthlyRent());
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        if (prices.size() < 2) {
            result.put("available", false);
            result.put("verdict", "样本不足，建议实地比价");
            return result;
        }
        Collections.sort(prices);
        int median = prices.get(prices.size() / 2);
        int low = (int) Math.round(median * 0.9);
        int high = (int) Math.round(median * 1.12);
        double delta = (target.getMonthlyRent() - median) * 100.0 / median;
        String verdict = delta > 12 ? "高于同区可比房源" : delta < -10 ? "低于同区可比房源" : "处于合理区间";

        result.put("available", true);
        result.put("median", median);
        result.put("fairLow", low);
        result.put("fairHigh", high);
        result.put("deltaPercent", Math.round(delta * 10) / 10.0);
        result.put("verdict", verdict);
        result.put("samples", prices.size());
        return result;
    }
}
