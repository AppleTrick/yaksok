package com.ssafy.yaksok.global.dto;

import com.ssafy.yaksok.global.exception.ErrorCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 기능: 공통(응답)
 * 하는 일: 오류 응답의 겉모양 {success:false, error:{code, message}}.
 */
@Getter
@AllArgsConstructor
public class ErrorResponse {

    private boolean success;
    private ErrorDetail error;

    /** 오류 코드로 오류 응답을 만든다 */
    public static ErrorResponse of(ErrorCode errorCode) {
        return new ErrorResponse(
                false,
                new ErrorDetail(
                        errorCode.getCode(),
                        errorCode.getMessage()
                )
        );
    }

    @Getter
    @AllArgsConstructor
    static class ErrorDetail {
        private String code;
        private String message;
    }
}


