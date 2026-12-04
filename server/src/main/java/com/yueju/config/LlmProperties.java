/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 大模型配置：OpenAI 兼容协议，适配硅基流动 / DeepSeek / 豆包方舟
 */
package com.yueju.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "yueju.llm")
public class LlmProperties {

    private boolean enabled = true;
    private String baseUrl = "https://api.siliconflow.cn/v1/chat/completions";
    private String apiKey = "";
    private String model = "deepseek-ai/DeepSeek-V4-Flash";
    private String visionModel = "Qwen/Qwen3-Omni-30B-A3B-Instruct";
    private String visionFallbackModel = "Qwen/Qwen3-VL-32B-Instruct";
    private double temperature = 0.3;
    private int maxTokens = 1400;
    private int timeoutMs = 75000;

    public boolean isReady() {
        return enabled && apiKey != null && !apiKey.isBlank();
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getVisionModel() {
        return visionModel;
    }

    public void setVisionModel(String visionModel) {
        this.visionModel = visionModel;
    }

    public String getVisionFallbackModel() {
        return visionFallbackModel;
    }

    public void setVisionFallbackModel(String visionFallbackModel) {
        this.visionFallbackModel = visionFallbackModel;
    }

    public double getTemperature() {
        return temperature;
    }

    public void setTemperature(double temperature) {
        this.temperature = temperature;
    }

    public int getMaxTokens() {
        return maxTokens;
    }

    public void setMaxTokens(int maxTokens) {
        this.maxTokens = maxTokens;
    }

    public int getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(int timeoutMs) {
        this.timeoutMs = timeoutMs;
    }
}
