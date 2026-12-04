/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-27
 * 大模型消息：content 既可以是纯文本，也可以是 text + image_url 多模态数组。
 * 统一在 OpenAI 兼容协议中序列化，网页与安卓端共用同一后端协议。
 */
package com.yueju.ai.client;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class LlmMessage {

    private String role;
    private Object content;

    public LlmMessage() {
    }

    public LlmMessage(String role, Object content) {
        this.role = role;
        this.content = content;
    }

    public static LlmMessage system(String content) {
        return new LlmMessage("system", content);
    }

    public static LlmMessage user(String content) {
        return new LlmMessage("user", content);
    }

    public static LlmMessage assistant(String content) {
        return new LlmMessage("assistant", content);
    }

    public static LlmMessage userWithImage(String text, String imageUrl) {
        List<Map<String, Object>> parts = new ArrayList<>();
        Map<String, Object> textPart = new LinkedHashMap<>();
        textPart.put("type", "text");
        textPart.put("text", text);
        parts.add(textPart);
        Map<String, Object> imagePart = new LinkedHashMap<>();
        imagePart.put("type", "image_url");
        Map<String, Object> imageUrlPart = new LinkedHashMap<>();
        imageUrlPart.put("url", imageUrl);
        imagePart.put("image_url", imageUrlPart);
        parts.add(imagePart);
        return new LlmMessage("user", parts);
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Object getContent() {
        return content;
    }

    public void setContent(Object content) {
        this.content = content;
    }
}
