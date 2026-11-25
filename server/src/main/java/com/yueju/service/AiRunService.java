/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * AI 审计服务：每次调用都留痕，后台可查
 */
package com.yueju.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yueju.ai.client.LlmResult;
import com.yueju.model.AiRun;
import com.yueju.repository.AdminRepository;
import com.yueju.util.TextUtil;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class AiRunService {

    private final AdminRepository adminRepository;
    private final ObjectMapper objectMapper;

    public AiRunService(AdminRepository adminRepository, ObjectMapper objectMapper) {
        this.adminRepository = adminRepository;
        this.objectMapper = objectMapper;
    }

    public Long save(String feature, String promptVersion, String input, String output,
                     LlmResult llmResult, String status, Map<String, Object> trace) {
        AiRun run = new AiRun();
        run.setFeature(feature);
        run.setPromptVersion(promptVersion);
        run.setModel(llmResult == null || llmResult.getModel().isEmpty()
                ? "local-fallback" : llmResult.getModel());
        run.setInputDigest(TextUtil.digest(input));
        run.setOutputDigest(TextUtil.digest(output));
        if (llmResult != null) {
            run.setPromptTokens(llmResult.getPromptTokens());
            run.setCompletionTokens(llmResult.getCompletionTokens());
            run.setTotalTokens(llmResult.getTotalTokens());
            run.setLatencyMs((int) llmResult.getLatencyMs());
        }
        run.setStatus(status);
        try {
            run.setTraceJson(trace == null ? "{}" : objectMapper.writeValueAsString(trace));
        } catch (Exception ex) {
            run.setTraceJson("{}");
        }
        return adminRepository.insertAiRun(run);
    }
}
