package com.ssafy.yaksok.global.exception;

import lombok.Getter;

/**
 * 기능: 공통(오류)
 * 하는 일: 화면에 보여 줄 오류. ErrorCode 하나를 담는다.
 * 연결: GlobalExceptionHandler가 응답으로 바꾼다
 */
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }
}

