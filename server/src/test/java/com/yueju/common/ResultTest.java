/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-12-04
 * 统一响应结构单元测试：code / message / data 装配校验
 */
package com.yueju.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ResultTest {

    @Test
    void ok_withData_shouldUseCode200() {
        Result<String> result = Result.ok("hello");
        assertEquals(200, result.getCode());
        assertEquals("操作成功", result.getMessage());
        assertEquals("hello", result.getData());
    }

    @Test
    void ok_withMessageAndData_shouldKeepBoth() {
        Result<Integer> result = Result.ok("删除成功", 7);
        assertEquals(200, result.getCode());
        assertEquals("删除成功", result.getMessage());
        assertEquals(7, result.getData());
    }

    @Test
    void fail_shouldCarryBusinessCodeAndNullData() {
        Result<Object> result = Result.fail(404, "房源不存在");
        assertEquals(404, result.getCode());
        assertEquals("房源不存在", result.getMessage());
        assertNull(result.getData());
    }
}
