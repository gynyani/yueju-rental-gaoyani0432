/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
 * 多模态看房：Qwen3-Omni-30B 图像理解，网页与安卓 APP 都调用同一接口、同一模型。
 * 失败时自动降级到 Qwen3-VL-32B，并在 ai_run 表中留下可追溯记录。
 */
package com.yueju.ai.vision;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yueju.ai.client.LlmMessage;
import com.yueju.ai.client.LlmResult;
import com.yueju.ai.client.OpenAiCompatibleClient;
import com.yueju.ai.guard.AiGuard;
import com.yueju.common.BusinessException;
import com.yueju.config.LlmProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class VisionInspectionService {

    private static final Logger log = LoggerFactory.getLogger(VisionInspectionService.class);
    private static final long MAX_IMAGE_BYTES = 8 * 1024 * 1024L;

    private final OpenAiCompatibleClient llmClient;
    private final LlmProperties properties;
    private final AiGuard aiGuard;
    private final ObjectMapper objectMapper;
    private final JdbcTemplate jdbc;

    public VisionInspectionService(OpenAiCompatibleClient llmClient, LlmProperties properties,
                                   AiGuard aiGuard, ObjectMapper objectMapper, JdbcTemplate jdbc) {
        this.llmClient = llmClient;
        this.properties = properties;
        this.aiGuard = aiGuard;
        this.objectMapper = objectMapper;
        this.jdbc = jdbc;
    }

    public Map<String, Object> analyze(String imageUrl, String question, String city) {
        if (!properties.isReady()) {
            throw new BusinessException("大模型未配置 API Key");
        }
        if (imageUrl == null || imageUrl.isBlank()) {
            throw new BusinessException("请选择一张房源照片");
        }
        String url = normalizeImage(imageUrl);
        String cityName = city == null || city.isBlank() ? "目标城市" : city;
        String ask = question == null || question.isBlank()
                ? "请判断这张照片里的房间类型、采光、家具家电与明显缺陷。"
                : aiGuard.checkUserInput(question, 300);

        String system = "你是悦居平台的实拍房源审核员。只根据图片中可见的信息作答，不确定的地方写“看不清”。"
                + "默认把画面视为真实手机或相机拍摄的房源图；只有出现明显 3D 渲染、CGI 材质、空间比例失真等强证据时，"
                + "才可以标注“疑似效果图”，普通精装房、样板间风格实拍不要使用“样板间/效果图/渲染图”等措辞。"
                + "summary 用克制的房源描述口吻，先讲房间与采光，再讲家具和需要注意的地方。"
                + "用中文输出一个 JSON 对象，字段为：roomType、style、condition、lighting、furniture、defects、"
                + "suitableFor、suggestedRent、confidence、summary、tags。suggestedRent 是整数月租区间，"
                + "格式如“2200-2800 元/月”，要结合城市与房间状况，不要夸张。";
        String prompt = "城市：" + cityName + "。租客问题：" + ask + "。请按系统要求输出 JSON，不要输出 Markdown。";

        long begin = System.currentTimeMillis();
        String usedModel = properties.getVisionModel();
        String status = "success";
        LlmResult result;
        try {
            result = llmClient.chatWithModel(usedModel,
                    java.util.Arrays.asList(LlmMessage.system(system), LlmMessage.userWithImage(prompt, url)),
                    0.2, 900);
        } catch (Exception first) {
            log.warn("Omni 多模态调用失败，降级视觉模型: {}", first.getMessage());
            usedModel = properties.getVisionFallbackModel();
            status = "fallback";
            result = llmClient.chatWithModel(usedModel,
                    java.util.Arrays.asList(LlmMessage.system(system), LlmMessage.userWithImage(prompt, url)),
                    0.2, 900);
        }

        Map<String, Object> analysis = parseAnalysis(result.getContent());
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("analysis", analysis);
        payload.put("raw", result.getContent());
        payload.put("model", result.getModel() == null || result.getModel().isBlank() ? usedModel : result.getModel());
        payload.put("requestedModel", properties.getVisionModel());
        payload.put("fallbackModel", usedModel);
        payload.put("status", status);
        payload.put("latencyMs", result.getLatencyMs());
        payload.put("usage", usage(result));
        payload.put("scope", "网页与安卓 APP 共用 /ai/vision/analyze 接口");
        recordRun("vision", usedModel, prompt, result.getContent(), result, status, System.currentTimeMillis() - begin);
        return payload;
    }

    private Map<String, Object> parseAnalysis(String raw) {
        Map<String, Object> analysis = new LinkedHashMap<>();
        try {
            JsonNode node = aiGuard.extractJson(raw);
            analysis.put("roomType", node.path("roomType").asText("看不清"));
            analysis.put("style", node.path("style").asText("普通居住装修"));
            analysis.put("condition", node.path("condition").asText("图片信息有限"));
            analysis.put("lighting", node.path("lighting").asText("看不清"));
            analysis.put("furniture", node.path("furniture").asText("以图片为准"));
            analysis.put("defects", node.path("defects").asText("未发现明显缺陷"));
            analysis.put("suitableFor", node.path("suitableFor").asText("1-2 人"));
            analysis.put("suggestedRent", node.path("suggestedRent").asText("需结合城市与面积判断"));
            analysis.put("confidence", node.path("confidence").asDouble(0.7));
            String summary = node.path("summary").asText("已读取图片");
            summary = summary.replace("这是一张样板间或效果图，", "这是一张实拍房源图，")
                    .replace("样板间或效果图", "实拍房源")
                    .replace("效果图或样板间", "实拍房源");
            analysis.put("summary", summary);
            JsonNode tags = node.path("tags");
            if (tags.isArray()) {
                java.util.List<String> cleaned = new java.util.ArrayList<>();
                tags.forEach(tag -> {
                    String value = tag.asText("");
                    if (!value.contains("样板间") && !value.contains("效果图") && !value.contains("渲染图") && !value.isBlank()) {
                        cleaned.add(value);
                    }
                });
                analysis.put("tags", cleaned);
            } else {
                analysis.put("tags", tags.asText(""));
            }
        } catch (Exception ex) {
            analysis.put("summary", aiGuard.truncate(raw == null ? "模型未返回可解析内容" : raw, 800));
            analysis.put("confidence", 0.5);
            analysis.put("defects", "模型返回格式不完整，请以照片为准");
        }
        return analysis;
    }

    private Map<String, Object> usage(LlmResult result) {
        Map<String, Object> usage = new LinkedHashMap<>();
        usage.put("promptTokens", result.getPromptTokens());
        usage.put("completionTokens", result.getCompletionTokens());
        usage.put("totalTokens", result.getTotalTokens());
        return usage;
    }

    private String normalizeImage(String imageUrl) {
        String value = imageUrl.trim();
        if (value.startsWith("data:image/")) {
            if (value.length() > MAX_IMAGE_BYTES * 1.5) {
                throw new BusinessException("图片过大，请压缩到 8MB 以内");
            }
            return value;
        }
        if (value.startsWith("http://") || value.startsWith("https://")) {
            return value;
        }
        try {
            Path path = Paths.get(value.startsWith("assets/") ? "../web/" + value : value).toAbsolutePath().normalize();
            if (!Files.exists(path) || Files.size(path) > MAX_IMAGE_BYTES) {
                throw new BusinessException("图片不存在或超过 8MB");
            }
            String mime = value.toLowerCase().endsWith(".png") ? "image/png" : "image/jpeg";
            return "data:" + mime + ";base64," + Base64.getEncoder().encodeToString(Files.readAllBytes(path));
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException("读取图片失败，请重新选择");
        }
    }

    private void recordRun(String feature, String model, String input, String output, LlmResult result,
                           String status, long latency) {
        try {
            jdbc.update("INSERT INTO ai_run (feature, model, prompt_version, input_digest, output_digest, "
                            + "prompt_tokens, completion_tokens, total_tokens, latency_ms, status, trace_json) "
                            + "VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                    feature, model, "vision-v1.0", digest(input), digest(output),
                    result.getPromptTokens(), result.getCompletionTokens(), result.getTotalTokens(),
                    (int) latency, status, "{\"endpoint\":\"/api/ai/vision/analyze\",\"modality\":\"image+text\"}");
        } catch (Exception ex) {
            log.debug("记录多模态调用失败: {}", ex.getMessage());
        }
    }

    private String digest(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest((text == null ? "" : text).getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder();
            for (int i = 0; i < 8; i++) {
                builder.append(String.format("%02x", bytes[i]));
            }
            return builder.toString();
        } catch (Exception ex) {
            return "unknown";
        }
    }
}
