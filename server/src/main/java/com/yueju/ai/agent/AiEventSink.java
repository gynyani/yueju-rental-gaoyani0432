/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * SSE 事件出口：把 Agent 的步骤、token、结果推给前端
 */
package com.yueju.ai.agent;

import java.util.Map;

public interface AiEventSink {

    void step(String key, String title, String status, String detail, long ms, Object data);

    void token(String token);

    void result(Map<String, Object> payload);

    void error(String message);

    void done();
}
