/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 大模型调用异常：上层捕获后走本地降级
 */
package com.yueju.ai.client;

public class LlmException extends RuntimeException {
    public LlmException(String message) {
        super(message);
    }

    public LlmException(String message, Throwable cause) {
        super(message, cause);
    }
}
