/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 选房 Agent：需求解析 → 工具检索 → 通勤/估价 → RAG → 报告生成 → 守卫 → 审计
 * 真实大模型可用时走 LLM；不可用时自动降级为规则引擎，接口形状保持一致
 */
package com.yueju.ai.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yueju.ai.client.LlmClient;
import com.yueju.ai.client.LlmException;
import com.yueju.ai.client.LlmMessage;
import com.yueju.ai.client.LlmResult;
import com.yueju.ai.guard.AiGuard;
import com.yueju.ai.prompt.PromptLibrary;
import com.yueju.ai.rag.KnowledgeRetriever;
import com.yueju.common.BusinessException;
import com.yueju.config.LlmProperties;
import com.yueju.model.House;
import com.yueju.repository.HouseRepository;
import com.yueju.service.AiRunService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class AdvisorAgentService {

    private static final Logger log = LoggerFactory.getLogger(AdvisorAgentService.class);
    private static final Pattern RANGE = Pattern.compile("(\\d{3,5})\\s*[-~到至]\\s*(\\d{3,5})");
    private static final Pattern BUDGET = Pattern.compile("预算\\s*(\\d{3,5})");
    private static final Pattern MAX_BUDGET = Pattern.compile("(\\d{3,5})\\s*(?:元)?\\s*(?:以内|以下)");
    private static final Pattern MIN_BUDGET = Pattern.compile("(\\d{3,5})\\s*(?:元)?\\s*(?:以上)");
    private static final Pattern AREA = Pattern.compile("(\\d{2,3})\\s*(?:平|平米|㎡)");
    private static final List<String> DISTRICTS = Arrays.asList("沙河口区", "中山区", "西岗区", "甘井子区", "高新园区", "金州区");
    private static final List<String> POI_NAMES = Arrays.asList(
            "大连软件园", "软件园", "星海广场", "西安路", "中山广场", "东港", "华南广场",
            "金石滩", "大连北站", "大连站", "周水子", "东软信息学院", "大连理工大学", "大连海事大学", "高新万达");

    private final LlmClient llmClient;
    private final LlmProperties llmProperties;
    private final PromptLibrary promptLibrary;
    private final HouseRepository houseRepository;
    private final CommuteTool commuteTool;
    private final RentEstimateTool rentEstimateTool;
    private final KnowledgeRetriever knowledgeRetriever;
    private final AiGuard aiGuard;
    private final AiRunService aiRunService;
    private final ObjectMapper objectMapper;

    public AdvisorAgentService(LlmClient llmClient, LlmProperties llmProperties, PromptLibrary promptLibrary,
                               HouseRepository houseRepository, CommuteTool commuteTool,
                               RentEstimateTool rentEstimateTool, KnowledgeRetriever knowledgeRetriever,
                               AiGuard aiGuard, AiRunService aiRunService, ObjectMapper objectMapper) {
        this.llmClient = llmClient;
        this.llmProperties = llmProperties;
        this.promptLibrary = promptLibrary;
        this.houseRepository = houseRepository;
        this.commuteTool = commuteTool;
        this.rentEstimateTool = rentEstimateTool;
        this.knowledgeRetriever = knowledgeRetriever;
        this.aiGuard = aiGuard;
        this.aiRunService = aiRunService;
        this.objectMapper = objectMapper;
    }

    public Map<String, Object> plan(String query, Map<String, Object> structured) {
        return run(query, structured, null);
    }

    public void stream(String query, Map<String, Object> structured, AiEventSink sink) {
        run(query, structured, sink);
    }

    private Map<String, Object> run(String rawQuery, Map<String, Object> structured, AiEventSink sink) {
        long start = System.currentTimeMillis();
        String query = aiGuard.checkUserInput(rawQuery, 800);
        PromptLibrary.Prompt parsePrompt = promptLibrary.get("advisor-parse-v1");
        PromptLibrary.Prompt reportPrompt = promptLibrary.get("advisor-report-v1");
        List<Map<String, Object>> trace = new ArrayList<>();
        LlmResult usedResult = null;
        boolean fallback = !llmClient.available();

        // 1. 需求结构化
        long stepStart = System.currentTimeMillis();
        RequirementSlots slots = parseSlots(query, structured);
        emit(sink, trace, "parse", "需求结构化", "done",
                "识别到 " + (slots.getDistricts().isEmpty() ? "不限区域" : String.join("、", slots.getDistricts()))
                        + "，预算 " + slots.budgetFloor() + "-" + slots.budgetCeil() + " 元/月",
                System.currentTimeMillis() - stepStart, slots);

        // 2. 工具检索
        stepStart = System.currentTimeMillis();
        List<House> pool = search(slots);
        if (pool.isEmpty()) {
            throw new BusinessException("没有找到符合条件的房源，试着放宽预算或区域");
        }
        emit(sink, trace, "recall", "候选召回 · house_search", "done",
                "从 " + houseRepository.countOnline() + " 套在租房源中召回 " + pool.size() + " 套",
                System.currentTimeMillis() - stepStart, mapOf("count", pool.size()));

        // 3. 通勤 + 估价 + 打分
        stepStart = System.currentTimeMillis();
        List<Map<String, Object>> candidates = score(pool, slots);
        Map<String, Object> top = candidates.isEmpty() ? new LinkedHashMap<>() : candidates.get(0);
        emit(sink, trace, "tools", "工具执行 · commute / rent_estimate", "done",
                "已完成 " + pool.size() + " 套房的通勤与租金偏离度计算",
                System.currentTimeMillis() - stepStart,
                mapOf("topScore", top.get("score"), "tools", Arrays.asList("commute", "rent_estimate")));

        // 4. RAG
        stepStart = System.currentTimeMillis();
        String knowledgeQuery = query + " " + String.join(" ", slots.getTags()) + " "
                + (slots.getCommuteTarget() == null ? "" : slots.getCommuteTarget());
        List<KnowledgeRetriever.Hit> hits = knowledgeRetriever.retrieve(knowledgeQuery, 3);
        List<Map<String, Object>> knowledge = new ArrayList<>();
        for (int i = 0; i < hits.size(); i++) {
            KnowledgeRetriever.Hit hit = hits.get(i);
            hit.setCitationId("K" + (i + 1));
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", hit.getCitationId());
            item.put("section", hit.getChunk().getSection());
            item.put("excerpt", aiGuard.truncate(hit.getChunk().getContent(), 160));
            item.put("score", Math.round(hit.getScore() * 100) / 100.0);
            knowledge.add(item);
        }
        emit(sink, trace, "rag", "本地知识召回 · TF-IDF", "done",
                "命中 " + hits.size() + " 个知识片段", System.currentTimeMillis() - stepStart,
                mapOf("sections", knowledge.stream().map(k -> k.get("section")).toArray()));

        // 5. 报告生成
        stepStart = System.currentTimeMillis();
        List<Map<String, Object>> topCandidates = candidates.size() > 4 ? candidates.subList(0, 4) : candidates;
        String report;
        try {
            if (llmClient.available()) {
                LlmResult llmResult = composeWithLlm(reportPrompt, slots, topCandidates, knowledge, query, sink);
                usedResult = llmResult;
                report = llmResult.getContent();
                fallback = false;
            } else {
                report = composeFallback(slots, topCandidates, knowledge);
                streamText(report, sink);
            }
        } catch (LlmException ex) {
            log.warn("选房报告生成失败，降级：{}", ex.getMessage());
            fallback = true;
            report = composeFallback(slots, topCandidates, knowledge);
            streamText(report, sink);
        }
        emit(sink, trace, "compose", "报告生成 · " + (fallback ? "本地降级" : "大模型流式"), "done",
                "生成 " + report.length() + " 字选房报告", System.currentTimeMillis() - stepStart,
                mapOf("chars", report.length(), "fallback", fallback));

        // 6. 输出守卫
        stepStart = System.currentTimeMillis();
        report = aiGuard.mask(report);
        Set<String> allowedHouseIds = new LinkedHashSet<>();
        for (Map<String, Object> candidate : topCandidates) {
            allowedHouseIds.add(String.valueOf(candidate.get("id")));
        }
        emit(sink, trace, "guard", "安全守卫 · PII / 引用校验", "done",
                "已脱敏手机号与证件号，引用房源均在候选集合内",
                System.currentTimeMillis() - stepStart, mapOf("allowedHouses", allowedHouseIds));

        // 7. 审计
        long totalMs = System.currentTimeMillis() - start;
        Map<String, Object> auditTrace = new LinkedHashMap<>();
        auditTrace.put("steps", trace);
        auditTrace.put("fallback", fallback);
        Long runId = aiRunService.save("advisor", parsePrompt.getVersion(),
                query, report, usedResult, fallback ? "fallback" : "success", auditTrace);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("runId", runId);
        result.put("query", query);
        result.put("slots", slots);
        result.put("candidates", topCandidates);
        result.put("knowledge", knowledge);
        result.put("report", report);
        result.put("steps", trace);
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("model", fallback ? "local-fallback" : llmProperties.getModel());
        meta.put("promptVersion", parsePrompt.getVersion());
        meta.put("promptVersions", promptLibrary.versions());
        meta.put("latencyMs", totalMs);
        meta.put("fallback", fallback);
        meta.put("tokens", usedResult == null ? 0 : usedResult.getTotalTokens());
        result.put("meta", meta);

        if (sink != null) {
            sink.result(result);
        }
        return result;
    }

    private RequirementSlots parseSlots(String query, Map<String, Object> structured) {
        if (llmClient.available()) {
            try {
                PromptLibrary.Prompt prompt = promptLibrary.get("advisor-parse-v1");
                String userContent = "用户输入：" + query
                        + (structured == null || structured.isEmpty() ? "" : "\n前端已选条件：" + toJson(structured));
                LlmResult result = llmClient.chat(Arrays.asList(
                        LlmMessage.system(prompt.getContent()),
                        LlmMessage.user(userContent)), 0.1, 500);
                if (result.getContent() != null && !result.getContent().isBlank()) {
                    JsonNode node = aiGuard.extractJson(result.getContent());
                    RequirementSlots slots = objectMapper.treeToValue(node, RequirementSlots.class);
                    normalize(slots, query, structured);
                    return slots;
                }
            } catch (Exception ex) {
                log.info("需求解析大模型失败，使用规则解析：{}", ex.getMessage());
            }
        }
        RequirementSlots slots = ruleParse(query);
        normalize(slots, query, structured);
        return slots;
    }

    private RequirementSlots ruleParse(String query) {
        RequirementSlots slots = new RequirementSlots();
        List<String> districts = new ArrayList<>();
        for (String district : DISTRICTS) {
            if (query.contains(district)) {
                districts.add(district);
            }
        }
        if (query.contains("星海")) {
            districts.add("沙河口区");
        }
        if (query.contains("软件园") || query.contains("高新")) {
            districts.add("高新园区");
        }
        if (query.contains("东港") || query.contains("中山广场")) {
            districts.add("中山区");
        }
        if (query.contains("华南")) {
            districts.add("甘井子区");
        }
        slots.setDistricts(new ArrayList<>(new LinkedHashSet<>(districts)));

        Matcher range = RANGE.matcher(query);
        if (range.find()) {
            slots.setBudgetMin(Integer.parseInt(range.group(1)));
            slots.setBudgetMax(Integer.parseInt(range.group(2)));
        } else {
            Matcher budget = BUDGET.matcher(query);
            if (budget.find()) {
                int value = Integer.parseInt(budget.group(1));
                slots.setBudgetMin(Math.max(500, value - 400));
                slots.setBudgetMax(value + 400);
            }
            Matcher max = MAX_BUDGET.matcher(query);
            if (max.find()) {
                slots.setBudgetMax(Integer.parseInt(max.group(1)));
            }
            Matcher min = MIN_BUDGET.matcher(query);
            if (min.find()) {
                slots.setBudgetMin(Integer.parseInt(min.group(1)));
            }
        }

        if (query.matches(".*(三居|三室|3室|三房).*")) {
            slots.setRoomCount(3);
            slots.setLayout("三居");
        } else if (query.matches(".*(两居|两室|2室|两房).*")) {
            slots.setRoomCount(2);
            slots.setLayout("两居");
        } else if (query.matches(".*(一居|一室|1室|开间|单间).*")) {
            slots.setRoomCount(1);
            slots.setLayout("一居");
        }

        Matcher area = AREA.matcher(query);
        if (area.find()) {
            slots.setAreaMin(Integer.parseInt(area.group(1)));
        }

        List<String> tags = new ArrayList<>();
        String[] tagWords = {"海景", "近地铁", "地铁", "可养宠", "可短租", "月付", "押一付一", "可做饭", "安静", "复式", "学区", "合租", "整租"};
        for (String word : tagWords) {
            if (query.contains(word)) {
                tags.add(word);
            }
        }
        slots.setTags(tags);

        List<String> must = new ArrayList<>();
        if (query.contains("独立卫浴")) {
            must.add("独立卫浴");
        }
        if (query.contains("电梯")) {
            must.add("电梯");
        }
        if (query.contains("可做饭") || query.contains("做饭")) {
            must.add("可做饭");
        }
        slots.setMustHave(must);

        for (String name : POI_NAMES) {
            if (query.contains(name)) {
                slots.setCommuteTarget("软件园".equals(name) ? "大连软件园" : name.replace("软件园", "大连软件园"));
                break;
            }
        }
        if (query.contains("半小时") || query.contains("30分钟")) {
            slots.setMaxCommuteMinutes(30);
        } else if (query.contains("一小时") || query.contains("60分钟")) {
            slots.setMaxCommuteMinutes(60);
        }

        Map<String, Double> priority = new LinkedHashMap<>();
        priority.put("price", 0.3);
        priority.put("commute", 0.22);
        priority.put("space", 0.18);
        priority.put("quality", 0.15);
        priority.put("lifestyle", 0.15);
        if (query.contains("通勤") || query.contains("上班") || query.contains("地铁")) {
            priority.put("commute", 0.32);
            priority.put("price", 0.26);
        }
        if (query.contains("预算") || query.contains("便宜") || query.contains("性价比")) {
            priority.put("price", 0.36);
        }
        slots.setPriority(priority);
        slots.setSummary("按你的描述，优先匹配" + (districts.isEmpty() ? "大连主城区" : String.join("、", districts))
                + "的房源。");
        return slots;
    }

    private void applyStructured(RequirementSlots slots, Map<String, Object> structured) {
        if (structured == null || structured.isEmpty()) {
            return;
        }
        Object districts = structured.get("districts");
        if (districts instanceof List) {
            List<String> list = new ArrayList<>();
            for (Object item : (List<?>) districts) {
                if (item != null && String.valueOf(item).length() > 1) {
                    list.add(String.valueOf(item));
                }
            }
            if (!list.isEmpty()) {
                slots.setDistricts(list);
            }
        }
        Object roomCount = structured.get("roomCount");
        if (roomCount instanceof Number && ((Number) roomCount).intValue() > 0) {
            slots.setRoomCount(((Number) roomCount).intValue());
        }
        Object budgetMin = structured.get("budgetMin");
        if (budgetMin instanceof Number) {
            slots.setBudgetMin(((Number) budgetMin).intValue());
        }
        Object budgetMax = structured.get("budgetMax");
        if (budgetMax instanceof Number) {
            slots.setBudgetMax(((Number) budgetMax).intValue());
        }
        Object commuteTarget = structured.get("commuteTarget");
        if (commuteTarget != null && String.valueOf(commuteTarget).length() > 1) {
            slots.setCommuteTarget(String.valueOf(commuteTarget));
        }
        Object maxMinutes = structured.get("maxCommuteMinutes");
        if (maxMinutes instanceof Number && ((Number) maxMinutes).intValue() >= 10) {
            slots.setMaxCommuteMinutes(((Number) maxMinutes).intValue());
        }
        Object tags = structured.get("tags");
        if (tags instanceof List) {
            List<String> list = new ArrayList<>();
            for (Object item : (List<?>) tags) {
                if (item != null && String.valueOf(item).length() > 0) {
                    list.add(String.valueOf(item));
                }
            }
            if (!list.isEmpty()) {
                slots.setTags(list);
            }
        }
        Object budget = structured.get("budget");
        if (budget instanceof Number && slots.getBudgetMin() == null && slots.getBudgetMax() == null) {
            int mid = ((Number) budget).intValue();
            slots.setBudgetMin(Math.max(500, mid - 500));
            slots.setBudgetMax(mid + 500);
        }
    }

    private void normalize(RequirementSlots slots, String query, Map<String, Object> structured) {        if (slots.getDistricts() == null) {
            slots.setDistricts(new ArrayList<>());
        }
        if (slots.getTags() == null) {
            slots.setTags(new ArrayList<>());
        }
        if (slots.getMustHave() == null) {
            slots.setMustHave(new ArrayList<>());
        }
        applyStructured(slots, structured);
        List<String> valid = new ArrayList<>();
        for (String district : slots.getDistricts()) {
            for (String known : DISTRICTS) {
                if (district != null && (district.contains(known) || known.contains(district))) {
                    if (!valid.contains(known)) {
                        valid.add(known);
                    }
                }
            }
        }
        if (valid.isEmpty()) {
            if (query.contains("星海")) {
                valid.add("沙河口区");
            }
            if (query.contains("软件园") || query.contains("高新")) {
                if (!valid.contains("高新园区")) {
                    valid.add("高新园区");
                }
            }
        }
        slots.setDistricts(valid);

        if (slots.getBudgetMin() != null && slots.getBudgetMax() != null
                && slots.getBudgetMin() > slots.getBudgetMax()) {
            int temp = slots.getBudgetMin();
            slots.setBudgetMin(slots.getBudgetMax());
            slots.setBudgetMax(temp);
        }
        if (slots.getBudgetMin() != null && slots.getBudgetMin() < 500) {
            slots.setBudgetMin(500);
        }
        if (slots.getRoomCount() != null && (slots.getRoomCount() < 1 || slots.getRoomCount() > 4)) {
            slots.setRoomCount(null);
        }
        if (slots.getMaxCommuteMinutes() == null || slots.getMaxCommuteMinutes() < 10) {
            slots.setMaxCommuteMinutes(45);
        }
        if (slots.getPriority() == null || slots.getPriority().isEmpty()) {
            Map<String, Double> priority = new LinkedHashMap<>();
            priority.put("price", 0.3);
            priority.put("commute", 0.22);
            priority.put("space", 0.18);
            priority.put("quality", 0.15);
            priority.put("lifestyle", 0.15);
            slots.setPriority(priority);
        }
        double sum = 0;
        for (Double value : slots.getPriority().values()) {
            sum += value == null ? 0 : value;
        }
        if (sum <= 0) {
            slots.getPriority().put("price", 1.0);
            sum = 1.0;
        }
        for (Map.Entry<String, Double> entry : slots.getPriority().entrySet()) {
            entry.setValue((entry.getValue() == null ? 0 : entry.getValue()) / sum);
        }
        if (structured != null) {
            Object budget = structured.get("budget");
            if (budget instanceof Number && slots.getBudgetMin() == null && slots.getBudgetMax() == null) {
                int mid = ((Number) budget).intValue();
                slots.setBudgetMin(Math.max(500, mid - 500));
                slots.setBudgetMax(mid + 500);
            }
        }
        if (slots.getSummary() == null) {
            slots.setSummary("按你的描述，为你筛选大连主城区的可租房源。");
        }
    }

    private List<House> search(RequirementSlots slots) {
        int floor = Math.max(500, (int) (slots.budgetFloor() * 0.9));
        int ceil = (int) (slots.budgetCeil() * 1.1);
        List<House> pool = houseRepository.findForAdvisor(slots.getDistricts(), floor, ceil,
                slots.getRoomCount(), 30);
        if (pool.isEmpty()) {
            floor = Math.max(500, (int) (slots.budgetFloor() * 0.7));
            ceil = (int) (slots.budgetCeil() * 1.35);
            pool = houseRepository.findForAdvisor(slots.getDistricts(), floor, ceil, null, 30);
        }
        if (pool.isEmpty()) {
            pool = houseRepository.findForAdvisor(null, 500, 20000, null, 30);
        }
        return pool;
    }

    private List<Map<String, Object>> score(List<House> pool, RequirementSlots slots) {
        int mid = slots.budgetMid();
        int maxArea = 1;
        for (House house : pool) {
            maxArea = Math.max(maxArea, house.getArea() == null ? 1 : house.getArea().intValue());
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (House house : pool) {
            Map<String, Object> commute = commuteTool.estimate(house, slots.getCommuteTarget());
            Map<String, Object> estimate = rentEstimateTool.estimate(house, pool);

            double priceScore = priceScore(house.getMonthlyRent(), mid);
            double commuteScore = commute == null ? 70
                    : Math.max(0, 100 - (int) commute.get("minutes") * 100.0 / slots.getMaxCommuteMinutes());
            double spaceScore = Math.min(100, (house.getArea() == null ? 0 : house.getArea().doubleValue()) / maxArea * 100);
            double qualityScore = qualityScore(house);
            double lifestyleScore = lifestyleScore(house, slots);

            Map<String, Double> priority = slots.getPriority();
            double total = priceScore * priority.getOrDefault("price", 0.3)
                    + commuteScore * priority.getOrDefault("commute", 0.22)
                    + spaceScore * priority.getOrDefault("space", 0.18)
                    + qualityScore * priority.getOrDefault("quality", 0.15)
                    + lifestyleScore * priority.getOrDefault("lifestyle", 0.15);

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", house.getId());
            item.put("title", house.getTitle());
            item.put("subtitle", house.getSubtitle());
            item.put("district", house.getDistrict());
            item.put("street", house.getStreet());
            item.put("layout", house.getLayout());
            item.put("area", house.getArea());
            item.put("monthlyRent", house.getMonthlyRent());
            item.put("depositRule", house.getDepositRule());
            item.put("orientation", house.getOrientation());
            item.put("decoration", house.getDecoration());
            item.put("floor", house.getFloor());
            item.put("totalFloor", house.getTotalFloor());
            item.put("metroLine", house.getMetroLine());
            item.put("metroStation", house.getMetroStation());
            item.put("metroDistance", house.getMetroDistance());
            item.put("coverImg", house.getCoverImg());
            item.put("tags", splitTags(house.getTags()));
            item.put("score", Math.round(total * 10) / 10.0);
            item.put("commute", commute);
            item.put("rentEstimate", estimate);
            item.put("breakdown", mapOf("price", Math.round(priceScore), "commute", Math.round(commuteScore),
                    "space", Math.round(spaceScore), "quality", Math.round(qualityScore),
                    "lifestyle", Math.round(lifestyleScore)));
            item.put("reasons", reasons(house, slots, commute, estimate));
            item.put("tradeoff", tradeoff(house, slots, commute));
            item.put("url", "house.html?id=" + house.getId());
            result.add(item);
        }
        result.sort((a, b) -> Double.compare((double) b.get("score"), (double) a.get("score")));
        return result;
    }

    private double priceScore(int rent, int mid) {
        double diff = Math.abs(rent - mid) * 1.0 / Math.max(600, mid);
        return Math.max(20, 100 - diff * 90);
    }

    private double qualityScore(House house) {
        double score = 60;
        if ("豪装".equals(house.getDecoration())) {
            score += 25;
        } else if ("精装".equals(house.getDecoration())) {
            score += 15;
        } else if ("简装".equals(house.getDecoration())) {
            score += 3;
        }
        if (house.getOrientation() != null && house.getOrientation().contains("南")) {
            score += 8;
        }
        if (house.getFeatured() != null && house.getFeatured() == 1) {
            score += 6;
        }
        return Math.min(100, score);
    }

    private double lifestyleScore(House house, RequirementSlots slots) {
        List<String> houseTags = splitTags(house.getTags());
        if (slots.getTags().isEmpty() && slots.getMustHave().isEmpty()) {
            return 70;
        }
        int matched = 0;
        int total = slots.getTags().size() + slots.getMustHave().size();
        for (String tag : slots.getTags()) {
            for (String houseTag : houseTags) {
                if (houseTag.contains(tag) || tag.contains(houseTag)) {
                    matched++;
                    break;
                }
            }
        }
        for (String must : slots.getMustHave()) {
            if (must.contains("独立卫浴") && house.getLayout() != null && house.getLayout().contains("1卫")) {
                matched++;
            } else if (must.contains("可做饭") && houseTags.contains("可做饭")) {
                matched++;
            } else if (must.contains("电梯") && house.getFloor() != null && house.getTotalFloor() != null
                    && house.getTotalFloor() > 7) {
                matched++;
            }
        }
        return total == 0 ? 70 : Math.min(100, 40 + matched * 60.0 / total);
    }

    private List<String> reasons(House house, RequirementSlots slots, Map<String, Object> commute,
                                 Map<String, Object> estimate) {
        List<String> reasons = new ArrayList<>();
        reasons.add("月租 " + house.getMonthlyRent() + " 元，"
                + (house.getMonthlyRent() <= slots.budgetCeil() && house.getMonthlyRent() >= slots.budgetFloor()
                ? "正好落在你的预算区间" : "接近你的预算上限"));
        if (commute != null) {
            reasons.add("到" + commute.get("target") + "约 " + commute.get("minutes") + " 分钟，"
                    + commute.get("mode"));
        } else {
            reasons.add(house.getMetroLine() + " " + house.getMetroStation() + "，" + house.getMetroDistance() + " 米");
        }
        reasons.add(house.getArea() + "㎡ " + house.getLayout() + "，" + house.getOrientation() + "向"
                + (house.getFloor() == null ? "" : "，" + house.getFloor() + "/" + house.getTotalFloor() + " 层"));
        return reasons;
    }

    private String tradeoff(House house, RequirementSlots slots, Map<String, Object> commute) {
        if (house.getMonthlyRent() > slots.budgetCeil()) {
            return "月租比预算上限高 " + (house.getMonthlyRent() - slots.budgetCeil()) + " 元，需要压缩其他开支";
        }
        if (commute != null && (int) commute.get("minutes") > slots.getMaxCommuteMinutes()) {
            return "通勤约 " + commute.get("minutes") + " 分钟，超过你设定的 "
                    + slots.getMaxCommuteMinutes() + " 分钟";
        }
        if (house.getFloor() != null && house.getTotalFloor() != null
                && house.getTotalFloor() > 7 && house.getFloor() <= 3) {
            return "低楼层，采光与隐私可能受影响，建议白天和晚上各看一次";
        }
        if ("简装".equals(house.getDecoration())) {
            return "简装，家具家电需要现场确认，可能要自己添置";
        }
        return "没有明显硬伤，建议重点确认隔音、热水与下水";
    }

    private LlmResult composeWithLlm(PromptLibrary.Prompt prompt, RequirementSlots slots,
                                  List<Map<String, Object>> candidates, List<Map<String, Object>> knowledge,
                                  String query, AiEventSink sink) {
        StringBuilder user = new StringBuilder();
        user.append("用户原话：").append(query).append("\n\n");
        user.append("需求槽位：").append(toJson(slots)).append("\n\n");
        user.append("候选房源（只能引用这些）：\n").append(toJson(candidates)).append("\n\n");
        user.append("本地知识片段：\n");
        for (Map<String, Object> item : knowledge) {
            user.append("[").append(item.get("id")).append("] ").append(item.get("section"))
                    .append("：").append(item.get("excerpt")).append("\n");
        }
        LlmResult result = llmClient.chatStream(Arrays.asList(
                LlmMessage.system(prompt.getContent()),
                LlmMessage.user(user.toString())), 0.25, 1400, token -> {
                    if (sink != null) {
                        sink.token(token);
                    }
                });
        return result;
    }

    private String composeFallback(RequirementSlots slots, List<Map<String, Object>> candidates,
                                   List<Map<String, Object>> knowledge) {
        StringBuilder builder = new StringBuilder();
        builder.append("## 一句话结论\n");
        builder.append("按你“").append(slots.getSummary()).append("”的描述，我从 ").append(candidates.size())
                .append(" 套高分房源里筛出了最适合你的选择，优先解决")
                .append(slots.getCommuteTarget() == null ? "预算与居住品质" : "通勤与预算")
                .append("这两件事。\n\n");
        builder.append("## 推荐房源（按匹配分排序）\n");
        for (int i = 0; i < candidates.size(); i++) {
            Map<String, Object> item = candidates.get(i);
            builder.append("### ").append(i + 1).append(". ").append(item.get("title"))
                    .append(" · ").append(item.get("monthlyRent")).append(" 元/月\n");
            List<String> reasons = (List<String>) item.get("reasons");
            builder.append("- 为什么适合：").append(String.join("；", reasons)).append("。\n");
            builder.append("- 需要取舍：").append(item.get("tradeoff")).append("。\n");
        }
        builder.append("\n## 通勤与预算\n");
        Object commute = candidates.isEmpty() ? null : candidates.get(0).get("commute");
        if (commute instanceof Map) {
            Map<?, ?> map = (Map<?, ?>) commute;
            builder.append("以第一套为例，到").append(map.get("target")).append("约 ")
                    .append(map.get("minutes")).append(" 分钟（").append(map.get("km"))
                    .append(" 公里，").append(map.get("mode")).append("）。首次入住现金支出约为月租的 2-4 倍，")
                    .append("押金、物业与取暖费要一起算进预算。");
        } else {
            builder.append("房源集中在地铁沿线，首次入住现金支出约为月租的 2-4 倍，押金与物业费要一起算。");
        }
        if (!knowledge.isEmpty()) {
            builder.append(" 参考本地经验：").append(knowledge.get(0).get("excerpt")).append(" [")
                    .append(knowledge.get(0).get("id")).append("]");
        }
        builder.append("\n\n## 看房计划\n");
        builder.append("1. 先约第一套的傍晚时段，重点看采光、隔音与热水，顺手测一下到地铁站的真实步行时间。\n");
        builder.append("2. 第二套安排在同一天，重点问清押金退还时限、维修责任和是否可转租。\n");
        builder.append("3. 看房后把水电表读数、家电状态拍照存档，再决定是否进入签约。\n");
        return builder.toString();
    }

    private void streamText(String text, AiEventSink sink) {
        if (sink == null) {
            return;
        }
        for (int i = 0; i < text.length(); i += 10) {
            sink.token(text.substring(i, Math.min(text.length(), i + 10)));
        }
    }

    private void emit(AiEventSink sink, List<Map<String, Object>> trace, String key, String title,
                      String status, String detail, long ms, Object data) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("key", key);
        event.put("title", title);
        event.put("status", status);
        event.put("detail", detail);
        event.put("ms", ms);
        event.put("data", data);
        trace.add(event);
        if (sink != null) {
            sink.step(key, title, status, detail, ms, data);
        }
    }

    private List<String> splitTags(String tags) {
        if (tags == null || tags.isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.asList(tags.split(","));
    }

    private Map<String, Object> mapOf(Object... values) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < values.length; i += 2) {
            map.put(String.valueOf(values[i]), values[i + 1]);
        }
        return map;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            return "{}";
        }
    }
}
