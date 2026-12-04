/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * AI 接口：选房 Agent（SSE 流式）、合同审查、口碑洞察、房源文案
 */
package com.yueju.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yueju.ai.agent.AiEventSink;
import com.yueju.ai.agent.AdvisorAgentService;
import com.yueju.ai.contract.ContractReviewService;
import com.yueju.ai.copy.ListingCopyService;
import com.yueju.ai.insight.ReviewInsightService;
import com.yueju.ai.prompt.PromptLibrary;
import com.yueju.ai.rag.KnowledgeRetriever;
import com.yueju.ai.vision.VisionInspectionService;
import com.yueju.common.Result;
import com.yueju.config.AuthInterceptor;
import com.yueju.config.LlmProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class AiController {

    private static final Logger log = LoggerFactory.getLogger(AiController.class);

    private final AdvisorAgentService advisorAgentService;
    private final ContractReviewService contractReviewService;
    private final ReviewInsightService reviewInsightService;
    private final ListingCopyService listingCopyService;
    private final PromptLibrary promptLibrary;
    private final KnowledgeRetriever knowledgeRetriever;
    private final VisionInspectionService visionInspectionService;
    private final LlmProperties llmProperties;
    private final ThreadPoolTaskExecutor aiExecutor;
    private final ObjectMapper objectMapper;

    public AiController(AdvisorAgentService advisorAgentService, ContractReviewService contractReviewService,
                        ReviewInsightService reviewInsightService, ListingCopyService listingCopyService,
                        PromptLibrary promptLibrary, KnowledgeRetriever knowledgeRetriever,
                        VisionInspectionService visionInspectionService,
                        LlmProperties llmProperties,
                        @Qualifier("aiExecutor") ThreadPoolTaskExecutor aiExecutor,
                        ObjectMapper objectMapper) {
        this.advisorAgentService = advisorAgentService;
        this.contractReviewService = contractReviewService;
        this.reviewInsightService = reviewInsightService;
        this.listingCopyService = listingCopyService;
        this.promptLibrary = promptLibrary;
        this.knowledgeRetriever = knowledgeRetriever;
        this.visionInspectionService = visionInspectionService;
        this.llmProperties = llmProperties;
        this.aiExecutor = aiExecutor;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/ai/info")
    public Result<Map<String, Object>> info() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("model", llmProperties.getModel());
        result.put("ready", llmClientReady());
        result.put("mode", llmClientReady() ? "live" : "fallback");
        result.put("baseUrl", llmProperties.getBaseUrl());
        result.put("promptVersions", promptLibrary.versions());
        result.put("knowledgeChunks", knowledgeRetriever.count());
        result.put("visionModel", llmProperties.getVisionModel());
        result.put("visionFallbackModel", llmProperties.getVisionFallbackModel());
        result.put("capability", "text + image understanding (Qwen3-Omni / Qwen3-VL)");
        result.put("features", new String[]{"advisor", "contract", "insight", "copy", "vision"});
        return Result.ok(result);
    }

    @PostMapping("/ai/vision/analyze")
    public Result<Map<String, Object>> vision(@RequestBody Map<String, Object> body) {
        String imageUrl = body == null ? "" : String.valueOf(body.getOrDefault("imageUrl", ""));
        String question = body == null ? "" : String.valueOf(body.getOrDefault("question", ""));
        String city = body == null ? "dalian" : String.valueOf(body.getOrDefault("city", "dalian"));
        return Result.ok("图片理解完成", visionInspectionService.analyze(imageUrl, question, city));
    }

    @PostMapping("/ai/advisor/plan")
    public Result<Map<String, Object>> advisorPlan(@RequestBody Map<String, Object> body) {
        String query = body == null ? null : String.valueOf(body.getOrDefault("query", ""));
        @SuppressWarnings("unchecked")
        Map<String, Object> structured = body == null ? null : (Map<String, Object>) body.get("structured");
        return Result.ok("方案已生成", advisorAgentService.plan(query, structured));
    }

    @PostMapping(value = "/ai/advisor/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter advisorStream(@RequestBody Map<String, Object> body) {
        String query = body == null ? null : String.valueOf(body.getOrDefault("query", ""));
        @SuppressWarnings("unchecked")
        Map<String, Object> structured = body == null ? null : (Map<String, Object>) body.get("structured");

        SseEmitter emitter = new SseEmitter(180_000L);
        SseSink sink = new SseSink(emitter, objectMapper);
        aiExecutor.execute(() -> {
            try {
                advisorAgentService.stream(query, structured, sink);
                sink.done();
            } catch (Exception ex) {
                log.warn("选房 Agent 执行失败: {}", ex.getMessage());
                sink.error(ex.getMessage() == null ? "AI 服务暂时不可用，请稍后重试" : ex.getMessage());
            }
        });
        return emitter;
    }

    @PostMapping("/ai/contract/review")
    public Result<Map<String, Object>> contractReview(@RequestBody Map<String, Object> body,
                                                      @RequestAttribute(name = AuthInterceptor.ATTR_ID, required = false) Long userId) {
        String text = body == null ? null : String.valueOf(body.getOrDefault("text", ""));
        String filename = body == null ? "未命名合同" : String.valueOf(body.getOrDefault("filename", "未命名合同"));
        return Result.ok("审查完成", contractReviewService.review(text, filename, userId));
    }

    @PostMapping("/admin/ai/insight")
    public Result<Map<String, Object>> insight(@RequestBody(required = false) Map<String, Object> body) {
        Long houseId = null;
        if (body != null && body.get("houseId") != null) {
            houseId = Long.valueOf(String.valueOf(body.get("houseId")));
        }
        return Result.ok("洞察已生成", reviewInsightService.analyze(houseId));
    }

    @PostMapping("/admin/ai/copy")
    public Result<Map<String, Object>> copy(@RequestBody Map<String, Object> body) {
        return Result.ok("文案已生成", listingCopyService.generate(body));
    }

    private boolean llmClientReady() {
        return llmProperties.isReady();
    }

    private static class SseSink implements AiEventSink {
        private final SseEmitter emitter;
        private final ObjectMapper objectMapper;

        private SseSink(SseEmitter emitter, ObjectMapper objectMapper) {
            this.emitter = emitter;
            this.objectMapper = objectMapper;
        }

        @Override
        public void step(String key, String title, String status, String detail, long ms, Object data) {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("key", key);
            payload.put("title", title);
            payload.put("status", status);
            payload.put("detail", detail);
            payload.put("ms", ms);
            payload.put("data", data);
            send("step", payload);
        }

        @Override
        public void token(String token) {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("t", token);
            send("token", payload);
        }

        @Override
        public void result(Map<String, Object> payload) {
            send("result", payload);
        }

        @Override
        public void error(String message) {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("message", message);
            send("error", payload);
            emitter.complete();
        }

        @Override
        public void done() {
            send("done", new LinkedHashMap<String, Object>());
            emitter.complete();
        }

        private void send(String event, Object payload) {
            try {
                emitter.send(SseEmitter.event().name(event)
                        .data(objectMapper.writeValueAsString(payload), MediaType.TEXT_PLAIN));
            } catch (Exception ignored) {
                // 客户端断开后无需继续推送
            }
        }
    }
}
