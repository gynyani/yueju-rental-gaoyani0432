/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-11-25
 * 业务异常：由全局异常处理器转为统一响应
 */
package com.yueju.common;

public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(String message) {
        this(400, message);
    }

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
