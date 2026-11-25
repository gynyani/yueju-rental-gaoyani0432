/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 通用文本工具：摘要、脱敏、判空
 */
package com.yueju.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.regex.Pattern;

public final class TextUtil {

    private static final Pattern PHONE = Pattern.compile("1[3-9]\\d{9}");
    private static final Pattern ID_CARD = Pattern.compile("\\d{17}[0-9Xx]");

    private TextUtil() {
    }

    public static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    public static String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    public static String digest(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(trimToEmpty(value).getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder();
            for (byte b : bytes) {
                builder.append(String.format(Locale.ROOT, "%02x", b));
            }
            return builder.toString();
        } catch (Exception ex) {
            return "";
        }
    }

    public static String maskSensitive(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        String masked = PHONE.matcher(value).replaceAll(match -> {
            String phone = match.group();
            return phone.substring(0, 3) + "****" + phone.substring(7);
        });
        masked = ID_CARD.matcher(masked).replaceAll(match -> {
            String id = match.group();
            return id.substring(0, 4) + "**********" + id.substring(14);
        });
        return masked;
    }

    public static String truncate(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength) + "…";
    }

    public static String join(Object... values) {
        StringBuilder builder = new StringBuilder();
        for (Object value : values) {
            if (value != null) {
                builder.append(value);
            }
        }
        return builder.toString();
    }
}
