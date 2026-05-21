package com.example.d1.common;

import lombok.Builder;
import lombok.Data;

/**
 * 统一API响应结果封装类
 * 用于控制器层返回统一格式的响应数据
 */
@Data
@Builder
public class Result<T> {
    // 状态码
    private int code;

    /**
     * 响应消息
     * 描述操作结果的文字信息
     */
    private String message;

    /**
     * 响应数据
     * 泛型类型，可根据实际需求返回不同类型的数据
     */
    private T data;

    public static <T> Result<T> success(T data) {
        return Result.<T>builder()
                .code(200)
                .message("success")
                .data(data)
                .build();
    }

    public static <T> Result<T> error(String message) {
        return Result.<T>builder()
                .code(500)
                .message(message)
                .data(null)
                .build();
    }

    public static <T> Result<T> error(int code, String message) {
        return Result.<T>builder()
                .code(code)
                .message(message)
                .data(null)
                .build();
    }
}
