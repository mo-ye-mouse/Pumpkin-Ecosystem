package com.example.d1.common;

import lombok.Data;

@Data
public class UploadResult<T> {
    private int code;
    private String message;
    private T data;

    private UploadResult(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public static <T> UploadResult<T> success(T data) {
        return new UploadResult<>(200, "success", data);
    }

    public static <T> UploadResult<T> error(String message) {
        return new UploadResult<>(500, message, null);
    }
}
