/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * OpenAI 兼容客户端：支持硅基流动 / DeepSeek / 豆包方舟的 chat/completions
 * 非流式用于结构化 JSON，流式用于选房报告 token 输出
 */
package com.yueju.ai.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yueju.config.LlmProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

@Component
public class OpenAiCompatibleClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(OpenAiCompatibleClient.class);

    private final LlmProperties properties;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;

    public OpenAiCompatibleClient(LlmProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10_000);
        factory.setReadTimeout(properties.getTimeoutMs());
        this.restTemplate = new RestTemplate(factory);
    }

    @Override
    public boolean available() {
        return properties.isReady();
    }

    @Override
    public LlmResult chat(List<LlmMessage> messages, double temperature, int maxTokens) {
        return chatWithModel(properties.getModel(), messages, temperature, maxTokens);
    }

    /**
     * 指定模型调用：普通文本走 DeepSeek，多模态看房走 Qwen3-Omni，协议完全一致。
     */
    public LlmResult chatWithModel(String model, List<LlmMessage> messages, double temperature, int maxTokens) {
        if (!available()) {
            throw new LlmException("未配置大模型 API Key");
        }
        long start = System.currentTimeMillis();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", messages);
        body.put("temperature", temperature);
        body.put("max_tokens", maxTokens);
        body.put("stream", false);

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + properties.getApiKey());
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(properties.getBaseUrl(), entity, String.class);
            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                throw new LlmException("大模型接口返回 " + response.getStatusCodeValue());
            }
            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode choices = root.path("choices");
            String content = choices.isArray() && choices.size() > 0
                    ? choices.get(0).path("message").path("content").asText("") : "";
            LlmResult result = new LlmResult();
            result.setContent(content);
            result.setModel(root.path("model").asText(model));
            fillUsage(result, root.path("usage"));
            result.setLatencyMs(System.currentTimeMillis() - start);
            return result;
        } catch (LlmException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("大模型非流式调用失败: {}", ex.getMessage());
            throw new LlmException("大模型调用失败：" + ex.getMessage(), ex);
        }
    }

    @Override
    public LlmResult chatStream(List<LlmMessage> messages, double temperature, int maxTokens,
                                Consumer<String> onToken) {
        if (!available()) {
            throw new LlmException("未配置大模型 API Key");
        }
        long start = System.currentTimeMillis();
        HttpURLConnection connection = null;
        StringBuilder content = new StringBuilder();
        LlmResult result = new LlmResult();
        try {
            URL url = new URL(properties.getBaseUrl());
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setConnectTimeout(10_000);
            connection.setReadTimeout(properties.getTimeoutMs());
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("Accept", "text/event-stream");
            connection.setRequestProperty("Authorization", "Bearer " + properties.getApiKey());

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", properties.getModel());
            body.put("messages", messages);
            body.put("temperature", temperature);
            body.put("max_tokens", maxTokens);
            body.put("stream", true);
            Map<String, Object> streamOptions = new LinkedHashMap<>();
            streamOptions.put("include_usage", true);
            body.put("stream_options", streamOptions);

            byte[] payload = objectMapper.writeValueAsBytes(body);
            try (OutputStream out = connection.getOutputStream()) {
                out.write(payload);
            }

            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) {
                String error = readAll(connection.getErrorStream());
                throw new LlmException("大模型流式接口返回 " + status + "：" + truncate(error, 300));
            }

            try (InputStream input = connection.getInputStream();
                 BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.startsWith("data:")) {
                        continue;
                    }
                    String data = line.substring(5).trim();
                    if (data.isEmpty() || "[DONE]".equals(data)) {
                        continue;
                    }
                    JsonNode chunk = objectMapper.readTree(data);
                    JsonNode delta = chunk.path("choices");
                    if (delta.isArray() && delta.size() > 0) {
                        String token = delta.get(0).path("delta").path("content").asText("");
                        if (!token.isEmpty()) {
                            content.append(token);
                            onToken.accept(token);
                        }
                        String finish = delta.get(0).path("finish_reason").asText("");
                        if (!finish.isEmpty()) {
                            result.setModel(chunk.path("model").asText(properties.getModel()));
                        }
                    }
                    if (chunk.has("usage")) {
                        fillUsage(result, chunk.path("usage"));
                    }
                }
            }
            result.setContent(content.toString());
            if (result.getModel().isEmpty()) {
                result.setModel(properties.getModel());
            }
            result.setLatencyMs(System.currentTimeMillis() - start);
            return result;
        } catch (LlmException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("大模型流式调用失败: {}", ex.getMessage());
            throw new LlmException("大模型流式调用失败：" + ex.getMessage(), ex);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private void fillUsage(LlmResult result, JsonNode usage) {
        result.setPromptTokens(usage.path("prompt_tokens").asInt(0));
        result.setCompletionTokens(usage.path("completion_tokens").asInt(0));
        result.setTotalTokens(usage.path("total_tokens").asInt(
                result.getPromptTokens() + result.getCompletionTokens()));
    }

    private String readAll(InputStream input) {
        if (input == null) {
            return "";
        }
        try (InputStream stream = input;
             BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            StringBuilder builder = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line);
            }
            return builder.toString();
        } catch (Exception ex) {
            return "";
        }
    }

    private String truncate(String value, int length) {
        return value == null || value.length() <= length ? value : value.substring(0, length) + "…";
    }
}

