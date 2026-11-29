package com.ssafy.yaksok.global.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 기능: 공통(응답)
 * 하는 일: 모든 API 응답의 겉모양 {success, data, message}.
 */
@Getter
@AllArgsConstructor
public class ApiResponse<T> {

    private boolean success;
    private T data;
    private String message;

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, data, null);
    }

    /** 데이터 없는 성공 응답 */
    public static ApiResponse<Void> success() {
        return new ApiResponse<>(true, null, null);
    }
}

