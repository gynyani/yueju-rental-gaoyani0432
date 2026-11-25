/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 通勤估算工具：本地 POI + Haversine 距离 + 地铁/地面速度模型
 */
package com.yueju.ai.agent;

import com.yueju.model.House;
import com.yueju.model.Poi;
import com.yueju.repository.HouseRepository;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class CommuteTool {

    private final HouseRepository houseRepository;

    public CommuteTool(HouseRepository houseRepository) {
        this.houseRepository = houseRepository;
    }

    public Map<String, Object> estimate(House house, String target) {
        if (target == null || target.isBlank()) {
            return null;
        }
        Poi poi = houseRepository.findPoiByName(target);
        if (poi == null) {
            return null;
        }
        double km = haversine(house.getLat().doubleValue(), house.getLng().doubleValue(),
                poi.getLat().doubleValue(), poi.getLng().doubleValue());
        boolean metro = house.getMetroLine() != null && !house.getMetroLine().isBlank();
        double speed = metro ? 28.0 : 18.0;
        int minutes = (int) Math.round(km / speed * 60 + (metro ? 6 : 3));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("target", poi.getName());
        result.put("km", Math.round(km * 10) / 10.0);
        result.put("minutes", minutes);
        result.put("mode", metro ? "地铁 + 步行" : "地面交通 / 骑行");
        return result;
    }

    private double haversine(double lat1, double lng1, double lat2, double lng2) {
        double earth = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earth * c;
    }
}
