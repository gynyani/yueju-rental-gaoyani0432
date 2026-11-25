/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 租客口碑洞察：评价 → 结构化优缺点 → 运营建议
 */
package com.yueju.ai.insight;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yueju.ai.client.LlmClient;
import com.yueju.ai.client.LlmMessage;
import com.yueju.ai.client.LlmResult;
import com.yueju.ai.guard.AiGuard;
import com.yueju.ai.prompt.PromptLibrary;
import com.yueju.common.BusinessException;
import com.yueju.config.LlmProperties;
import com.yueju.model.HouseComment;
import com.yueju.repository.BusinessRepository;
import com.yueju.service.AiRunService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReviewInsightService {

    private static final Logger log = LoggerFactory.getLogger(ReviewInsightService.class);

    private final LlmClient llmClient;
    private final LlmProperties llmProperties;
    private final PromptLibrary promptLibrary;
    private final BusinessRepository businessRepository;
    private final AiGuard aiGuard;
    private final AiRunService aiRunService;
    private final ObjectMapper objectMapper;

    public ReviewInsightService(LlmClient llmClient, LlmProperties llmProperties, PromptLibrary promptLibrary,
                                BusinessRepository businessRepository, AiGuard aiGuard,
                                AiRunService aiRunService, ObjectMapper objectMapper) {
        this.llmClient = llmClient;
        this.llmProperties = llmProperties;
        this.promptLibrary = promptLibrary;
        this.businessRepository = businessRepository;
        this.aiGuard = aiGuard;
        this.aiRunService = aiRunService;
        this.objectMapper = objectMapper;
    }

    public Map<String, Object> analyze(Long houseId) {
        long start = System.currentTimeMillis();
        List<HouseComment> comments = houseId == null
                ? businessRepository.allVisibleComments(30)
                : businessRepository.commentsByHouse(houseId);
        if (comments.isEmpty()) {
            throw new BusinessException("该房源还没有可分析的公开评价");
        }
        StringBuilder text = new StringBuilder();
        int scoreSum = 0;
        for (HouseComment comment : comments) {
            scoreSum += comment.getScore() == null ? 5 : comment.getScore();
            text.append("- 评分").append(comment.getScore()).append("：").append(comment.getContent()).append("\n");
        }
        int avg = Math.round(scoreSum / (float) comments.size() * 10) / 10;

        PromptLibrary.Prompt prompt = promptLibrary.get("insight-v1");
        JsonNode json = null;
        LlmResult llmResult = null;
        boolean fallback = !llmClient.available();
        if (llmClient.available()) {
            try {
                String user = "房源评价共 " + comments.size() + " 条，平均评分 " + avg + " 分：\n" + text;
                llmResult = llmClient.chat(Arrays.asList(
                        LlmMessage.system(prompt.getContent()),
                        LlmMessage.user(user)), 0.2, 900);
                json = aiGuard.extractJson(llmResult.getContent());
                fallback = false;
            } catch (Exception ex) {
                log.warn("口碑洞察大模型失败，使用本地统计：{}", ex.getMessage());
                fallback = true;
            }
        }

        Map<String, Object> result = json == null ? localInsight(comments, avg) : parse(json);
        result.put("commentCount", comments.size());
        result.put("avgScore", avg);
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("model", fallback ? "local-fallback" : llmProperties.getModel());
        meta.put("promptVersion", prompt.getVersion());
        meta.put("fallback", fallback);
        meta.put("latencyMs", System.currentTimeMillis() - start);
        meta.put("tokens", llmResult == null ? 0 : llmResult.getTotalTokens());
        result.put("meta", meta);

        Long runId = aiRunService.save("insight", prompt.getVersion(), text.toString(),
                String.valueOf(result.get("summary")), llmResult, fallback ? "fallback" : "success",
                mapOf("comments", comments.size(), "houseId", houseId));
        result.put("runId", runId);
        return result;
    }

    private Map<String, Object> parse(JsonNode json) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("overallSentiment", json.path("overallSentiment").asText("neutral"));
        result.put("score", json.path("score").asInt(70));
        result.put("summary", json.path("summary").asText(""));
        List<Map<String, Object>> aspects = new ArrayList<>();
        for (JsonNode node : json.path("aspects")) {
            Map<String, Object> aspect = new LinkedHashMap<>();
            aspect.put("name", node.path("name").asText(""));
            aspect.put("sentiment", node.path("sentiment").asText("neutral"));
            aspect.put("count", node.path("count").asInt(0));
            aspect.put("evidence", node.path("evidence").asText(""));
            aspects.add(aspect);
        }
        result.put("aspects", aspects);
        result.put("pros", stringList(json.path("pros")));
        result.put("cons", stringList(json.path("cons")));
        result.put("suggestions", stringList(json.path("suggestions")));
        return result;
    }

    private List<String> stringList(JsonNode array) {
        List<String> list = new ArrayList<>();
        for (JsonNode node : array) {
            if (node.asText().length() > 1) {
                list.add(node.asText());
            }
        }
        return list;
    }

    private Map<String, Object> localInsight(List<HouseComment> comments, int avg) {
        String[] positiveWords = {"好", "满意", "方便", "舒服", "喜欢", "推荐", "干净", "安静", "加分"};
        String[] negativeWords = {"贵", "吵", "远", "小", "差", "慢", "风大", "一般", "少"};
        int positive = 0;
        int negative = 0;
        List<String> pros = new ArrayList<>();
        List<String> cons = new ArrayList<>();
        for (HouseComment comment : comments) {
            String content = comment.getContent();
            boolean pos = false;
            boolean neg = false;
            for (String word : positiveWords) {
                if (content.contains(word)) {
                    pos = true;
                }
            }
            for (String word : negativeWords) {
                if (content.contains(word)) {
                    neg = true;
                }
            }
            if (pos) {
                positive++;
                if (pros.size() < 3) {
                    pros.add(aiGuard.truncate(content, 30));
                }
            }
            if (neg) {
                negative++;
                if (cons.size() < 3) {
                    cons.add(aiGuard.truncate(content, 30));
                }
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        String sentiment = positive > negative ? "positive" : negative > positive ? "negative" : "neutral";
        result.put("overallSentiment", sentiment);
        result.put("score", Math.round(avg * 20));
        result.put("summary", "共 " + comments.size() + " 条评价，平均 " + avg + " 分；"
                + (positive > negative ? "整体偏正面，通勤与采光是被提到最多的优点。" : "正负评价接近，建议关注差评里的具体问题。"));
        result.put("aspects", new ArrayList<>());
        result.put("pros", pros.isEmpty() ? Arrays.asList("采光与通勤被多次提到") : pros);
        result.put("cons", cons.isEmpty() ? Arrays.asList("暂无明显集中差评") : cons);
        result.put("suggestions", Arrays.asList("把高频好评写进房源详情首屏", "针对差评中的噪音与费用问题补充说明"));
        return result;
    }

    private Map<String, Object> mapOf(Object... values) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < values.length; i += 2) {
            map.put(String.valueOf(values[i]), values[i + 1]);
        }
        return map;
    }
}
