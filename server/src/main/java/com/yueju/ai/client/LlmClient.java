/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 大模型客户端接口：非流式 + 流式（SSE）
 */
package com.yueju.ai.client;

import java.util.List;
import java.util.function.Consumer;

public interface LlmClient {

    boolean available();

    LlmResult chat(List<LlmMessage> messages, double temperature, int maxTokens);

    LlmResult chatStream(List<LlmMessage> messages, double temperature, int maxTokens,
                         Consumer<String> onToken);
}
