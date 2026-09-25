package com.example.booth.common;

import lombok.Getter;

/**
 * 业务异常。
 * code=409 表示并发冲突/状态冲突：前端需要提示冲突并刷新到最新结果；
 * code=400 表示普通参数或规则校验失败（单件失败只影响这一次提交）。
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
