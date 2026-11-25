/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 房源文案生成：后台发布房源时生成标题、介绍与标签
 */
package com.yueju.ai.copy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yueju.ai.client.LlmClient;
import com.yueju.ai.client.LlmMessage;
import com.yueju.ai.client.LlmResult;
import com.yueju.ai.guard.AiGuard;
import com.yueju.ai.prompt.PromptLibrary;
import com.yueju.common.BusinessException;
import com.yueju.config.LlmProperties;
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
public class ListingCopyService {

    private static final Logger log = LoggerFactory.getLogger(ListingCopyService.class);

    private final LlmClient llmClient;
    private final LlmProperties llmProperties;
    private final PromptLibrary promptLibrary;
    private final AiGuard aiGuard;
    private final AiRunService aiRunService;
    private final ObjectMapper objectMapper;

    public ListingCopyService(LlmClient llmClient, LlmProperties llmProperties, PromptLibrary promptLibrary,
                              AiGuard aiGuard, AiRunService aiRunService, ObjectMapper objectMapper) {
        this.llmClient = llmClient;
        this.llmProperties = llmProperties;
        this.promptLibrary = promptLibrary;
        this.aiGuard = aiGuard;
        this.aiRunService = aiRunService;
        this.objectMapper = objectMapper;
    }

    public Map<String, Object> generate(Map<String, Object> input) {
        long start = System.currentTimeMillis();
        String title = str(input.get("title"));
        String district = str(input.get("district"));
        String layout = str(input.get("layout"));
        String area = str(input.get("area"));
        String rent = str(input.get("monthlyRent"));
        String tags = str(input.get("tags"));
        String highlights = str(input.get("highlights"));
        String metro = str(input.get("metroLine")) + " " + str(input.get("metroStation")) + " " + str(input.get("metroDistance")) + "米";

        if (title.length() + district.length() + layout.length() < 3) {
            throw new BusinessException("请先填写标题、区域和户型");
        }
        String user = "房源基础信息：\n标题：" + title + "\n区域：" + district + "\n户型：" + layout
                + "\n面积：" + area + "㎡\n月租：" + rent + " 元/月\n标签：" + tags
                + "\n亮点：" + highlights + "\n地铁：" + metro;

        PromptLibrary.Prompt prompt = promptLibrary.get("copy-v1");
        JsonNode json = null;
        LlmResult llmResult = null;
        boolean fallback = !llmClient.available();
        if (llmClient.available()) {
            try {
                llmResult = llmClient.chat(Arrays.asList(
                        LlmMessage.system(prompt.getContent()),
                        LlmMessage.user(user)), 0.6, 900);
                json = aiGuard.extractJson(llmResult.getContent());
                fallback = false;
            } catch (Exception ex) {
                log.warn("房源文案大模型失败，使用本地模板：{}", ex.getMessage());
                fallback = true;
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        if (json != null) {
            result.put("titles", strings(json.path("titles")));
            result.put("subtitle", json.path("subtitle").asText(""));
            result.put("intro", json.path("intro").asText(""));
            result.put("tags", strings(json.path("tags")));
            result.put("audience", json.path("audience").asText(""));
        } else {
            result.putAll(localCopy(title, district, layout, area, rent, tags, highlights));
        }
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("model", fallback ? "local-fallback" : llmProperties.getModel());
        meta.put("promptVersion", prompt.getVersion());
        meta.put("fallback", fallback);
        meta.put("latencyMs", System.currentTimeMillis() - start);
        meta.put("tokens", llmResult == null ? 0 : llmResult.getTotalTokens());
        result.put("meta", meta);

        Long runId = aiRunService.save("copy", prompt.getVersion(), user, String.valueOf(result.get("intro")),
                llmResult, fallback ? "fallback" : "success", mapOf("titles", result.get("titles")));
        result.put("runId", runId);
        return result;
    }

    private Map<String, Object> localCopy(String title, String district, String layout, String area,
                                          String rent, String tags, String highlights) {
        Map<String, Object> result = new LinkedHashMap<>();
        String base = title.isBlank() ? district + " " + layout + " 好房" : title;
        List<String> titles = new ArrayList<>();
        titles.add(district + "·" + layout + "，通勤与生活都顺手");
        titles.add(base + "｜" + rent + " 元/月");
        titles.add(layout + " " + area + "㎡，一个人也能住得体面");
        result.put("titles", titles);
        result.put("subtitle", district + "生活圈，" + (tags.isBlank() ? "拎包入住" : tags));
        result.put("intro", "这套房子在" + district + "，" + layout + "、" + area + "㎡，月租 " + rent
                + " 元。 " + (highlights.isBlank() ? "采光和动线都比较舒服，适合长期稳定居住。" : highlights)
                + " 房间不追求网红装修，但日常要用的东西都在，搬进来就能开始生活。");
        result.put("tags", tags.isBlank()
                ? Arrays.asList("拎包入住", "采光好", "近生活配套")
                : Arrays.asList(tags.split(",")).subList(0, Math.min(5, tags.split(",").length)));
        result.put("audience", "在" + district + "及周边上班、希望通勤稳定的年轻租客");
        return result;
    }

    private List<String> strings(JsonNode array) {
        List<String> list = new ArrayList<>();
        for (JsonNode node : array) {
            if (node.asText().length() > 0) {
                list.add(node.asText());
            }
        }
        return list;
    }

    private String str(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private Map<String, Object> mapOf(Object... values) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < values.length; i += 2) {
            map.put(String.valueOf(values[i]), values[i + 1]);
        }
        return map;
    }
}
