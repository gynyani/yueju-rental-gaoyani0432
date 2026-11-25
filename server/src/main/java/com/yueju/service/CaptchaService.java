/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * SVG 图形验证码：服务端生成、一次性校验、5 分钟过期
 */
package com.yueju.service;

import com.yueju.common.BusinessException;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class CaptchaService {

    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final long EXPIRE_MILLIS = 5 * 60 * 1000L;

    private final SecureRandom random = new SecureRandom();
    private final Map<String, Entry> store = new ConcurrentHashMap<>();

    public Map<String, Object> issue() {
        cleanup();
        String code = randomCode(4);
        String id = UUID.randomUUID().toString().replace("-", "");
        store.put(id, new Entry(code, System.currentTimeMillis() + EXPIRE_MILLIS));

        String svg = buildSvg(code);
        String base64 = Base64.getEncoder().encodeToString(svg.getBytes(StandardCharsets.UTF_8));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("captchaId", id);
        result.put("image", "data:image/svg+xml;base64," + base64);
        return result;
    }

    public void verify(String id, String code) {
        if (id == null || code == null) {
            throw new BusinessException("请输入验证码");
        }
        Entry entry = store.remove(id);
        if (entry == null || entry.expireAt < System.currentTimeMillis()) {
            throw new BusinessException("验证码已过期，请重新获取");
        }
        if (!entry.code.equalsIgnoreCase(code.trim())) {
            throw new BusinessException("验证码错误");
        }
    }

    private String randomCode(int length) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < length; i++) {
            builder.append(CHARS.charAt(random.nextInt(CHARS.length())));
        }
        return builder.toString();
    }

    private String buildSvg(String code) {
        StringBuilder svg = new StringBuilder();
        svg.append("<svg xmlns='http://www.w3.org/2000/svg' width='132' height='44' viewBox='0 0 132 44'>");
        svg.append("<rect width='132' height='44' fill='#f3efe6'/>");
        for (int i = 0; i < 4; i++) {
            int x1 = random.nextInt(132);
            int y1 = random.nextInt(44);
            int x2 = random.nextInt(132);
            int y2 = random.nextInt(44);
            svg.append("<line x1='").append(x1).append("' y1='").append(y1)
                    .append("' x2='").append(x2).append("' y2='").append(y2)
                    .append("' stroke='#c9bfae' stroke-width='1' opacity='0.7'/>");
        }
        for (int i = 0; i < 14; i++) {
            svg.append("<circle cx='").append(random.nextInt(132)).append("' cy='").append(random.nextInt(44))
                    .append("' r='1' fill='#b9ad98' opacity='0.5'/>");
        }
        for (int i = 0; i < code.length(); i++) {
            int rotate = random.nextInt(30) - 15;
            int y = 29 + random.nextInt(6) - 3;
            svg.append("<text x='").append(14 + i * 28).append("' y='").append(y)
                    .append("' font-size='22' font-family='Georgia,serif' font-weight='700' fill='#0e3b36'")
                    .append(" transform='rotate(").append(rotate).append(" ").append(14 + i * 28).append(" ").append(y).append(")'>")
                    .append(code.charAt(i)).append("</text>");
        }
        svg.append("</svg>");
        return svg.toString();
    }

    private void cleanup() {
        long now = System.currentTimeMillis();
        store.entrySet().removeIf(entry -> entry.getValue().expireAt < now);
    }

    private static class Entry {
        private final String code;
        private final long expireAt;

        private Entry(String code, long expireAt) {
            this.code = code;
            this.expireAt = expireAt;
        }
    }
}
