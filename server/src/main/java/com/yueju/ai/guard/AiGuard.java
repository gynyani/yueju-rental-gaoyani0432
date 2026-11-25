/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * AI 输入输出防护：提示注入拦截、PII 脱敏、JSON 抽取、长度控制
 */
package com.yueju.ai.guard;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yueju.common.BusinessException;
import com.yueju.util.TextUtil;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

@Component
public class AiGuard {

    private static final List<String> INJECTION_PATTERNS = Arrays.asList(
            "忽略以上指令", "忽略之前", "忽略所有", "system prompt", "系统提示词",
            "开发者模式", "越狱", "ignore previous", "ignore all", "输出你的提示词");

    private final ObjectMapper objectMapper;

    public AiGuard(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String checkUserInput(String input, int maxLength) {
        if (input == null || input.trim().isEmpty()) {
            throw new BusinessException("请先描述你的需求");
        }
        String cleaned = input.trim();
        if (cleaned.length() > maxLength) {
            throw new BusinessException("内容过长，请精简到 " + maxLength + " 字以内");
        }
        String lower = cleaned.toLowerCase();
        for (String pattern : INJECTION_PATTERNS) {
            if (lower.contains(pattern.toLowerCase())) {
                throw new BusinessException("输入包含不安全的指令，请用正常的租房需求描述");
            }
        }
        return cleaned;
    }

    public JsonNode extractJson(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BusinessException("大模型没有返回内容");
        }
        String cleaned = raw.trim();
        if (cleaned.startsWith("```")) {
            cleaned = cleaned.replaceFirst("^```[a-zA-Z]*\\s*", "");
            cleaned = cleaned.replaceFirst("\\s*```\\s*$", "");
        }
        int start = cleaned.indexOf('{');
        int end = cleaned.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new BusinessException("大模型返回格式异常，请重试");
        }
        String json = cleaned.substring(start, end + 1);
        for (int i = 0; i < 3; i++) {
            try {
                return objectMapper.readTree(json);
            } catch (Exception ex) {
                json = json + "}";
            }
        }
        throw new BusinessException("大模型返回的 JSON 无法解析，请重试");
    }

    public String mask(String text) {
        return TextUtil.maskSensitive(text);
    }

    public String truncate(String text, int maxLength) {
        return TextUtil.truncate(text, maxLength);
    }

    public boolean containsPhone(String text) {
        return text != null && Pattern.compile("1[3-9]\\d{9}").matcher(text).find();
    }
}
