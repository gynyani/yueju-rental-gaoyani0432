/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 提示词库：从 classpath:prompts 读取，带版本号，便于审计
 */
package com.yueju.ai.prompt;

import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class PromptLibrary {

    private static final Pattern VERSION = Pattern.compile("version:\\s*([A-Za-z0-9._-]+)");

    private final Map<String, Prompt> prompts = new LinkedHashMap<>();

    public PromptLibrary() {
        load();
    }

    private void load() {
        try {
            Resource[] resources = new PathMatchingResourcePatternResolver()
                    .getResources("classpath:prompts/*.md");
            for (Resource resource : resources) {
                String filename = resource.getFilename();
                if (filename == null) {
                    continue;
                }
                String key = filename.replace(".md", "");
                StringBuilder content = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        content.append(line).append('\n');
                    }
                }
                String version = "v1";
                Matcher matcher = VERSION.matcher(content.toString());
                if (matcher.find()) {
                    version = matcher.group(1);
                }
                prompts.put(key, new Prompt(key, version, content.toString()));
            }
        } catch (Exception ignored) {
            // 提示词缺失时由服务内的兜底文案处理
        }
    }

    public Prompt get(String key) {
        Prompt prompt = prompts.get(key);
        if (prompt == null) {
            return new Prompt(key, "v1", "你是悦居大连租房平台的智能助手。");
        }
        return prompt;
    }

    public Map<String, String> versions() {
        Map<String, String> result = new LinkedHashMap<>();
        for (Map.Entry<String, Prompt> entry : prompts.entrySet()) {
            result.put(entry.getKey(), entry.getValue().getVersion());
        }
        return result;
    }

    public static class Prompt {
        private final String id;
        private final String version;
        private final String content;

        public Prompt(String id, String version, String content) {
            this.id = id;
            this.version = version;
            this.content = content;
        }

        public String getId() {
            return id;
        }

        public String getVersion() {
            return version;
        }

        public String getContent() {
            return content;
        }
    }
}
