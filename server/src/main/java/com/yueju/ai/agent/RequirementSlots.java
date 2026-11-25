/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 选房需求槽位：大模型结构化解析的落点
 */
package com.yueju.ai.agent;

import lombok.Data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Data
public class RequirementSlots {

    private String intent = "rent";
    private List<String> districts = new ArrayList<>();
    private Integer budgetMin;
    private Integer budgetMax;
    private Integer roomCount;
    private String layout;
    private Integer areaMin;
    private String commuteTarget;
    private Integer maxCommuteMinutes = 45;
    private List<String> tags = new ArrayList<>();
    private List<String> mustHave = new ArrayList<>();
    private Map<String, Double> priority = new LinkedHashMap<>();
    private String summary;

    public int budgetMid() {
        int min = budgetMin == null ? 1500 : budgetMin;
        int max = budgetMax == null ? min + 1200 : budgetMax;
        return (min + max) / 2;
    }

    public int budgetFloor() {
        return budgetMin == null ? Math.max(800, budgetMid() - 1200) : budgetMin;
    }

    public int budgetCeil() {
        return budgetMax == null ? budgetMid() + 1500 : budgetMax;
    }
}
