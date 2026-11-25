/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 读取 server/.env：密钥只落本地，不进入代码与 Git
 */
package com.yueju.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DotenvEnvironmentPostProcessor implements EnvironmentPostProcessor {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        Path envFile = Paths.get(".env");
        if (!Files.exists(envFile)) {
            return;
        }
        Map<String, Object> values = new LinkedHashMap<>();
        try {
            List<String> lines = Files.readAllLines(envFile, StandardCharsets.UTF_8);
            for (String raw : lines) {
                String line = raw.trim();
                if (line.isEmpty() || line.startsWith("#") || !line.contains("=")) {
                    continue;
                }
                int index = line.indexOf('=');
                String key = line.substring(0, index).trim();
                String value = line.substring(index + 1).trim();
                if ((value.startsWith("\"") && value.endsWith("\"")) || (value.startsWith("'") && value.endsWith("'"))) {
                    value = value.substring(1, value.length() - 1);
                }
                values.put(key, value);
            }
            if (!values.isEmpty()) {
                environment.getPropertySources().addFirst(new MapPropertySource("yuejuDotenv", values));
            }
        } catch (IOException ignored) {
            // .env 缺失时走 application.yml 的默认值
        }
    }
}
