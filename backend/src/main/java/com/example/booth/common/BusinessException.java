package com.example.booth.common;

import lombok.Getter;

/**
 * 业务异常。conflict=true 表示并发冲突（HTTP 语义 409），前端需提示并刷新到最新结果。
 */
@Getter
public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(String message) {
        this(400, message);
    }

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public static BusinessException conflict(String message) {
        return new BusinessException(409, message);
    }
}
