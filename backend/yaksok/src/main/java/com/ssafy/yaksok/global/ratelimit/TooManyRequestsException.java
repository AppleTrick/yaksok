package com.ssafy.yaksok.global.ratelimit;

import lombok.Getter;

/**
 * 기능: 공통(요청 제한)
 * 하는 일: 요청 제한 초과. 다시 시도할 때까지 남은 초를 담는다.
 */
@Getter
public class TooManyRequestsException extends RuntimeException {

    private final long retryAfterSeconds;

    public TooManyRequestsException(long retryAfterSeconds) {
        super("요청이 너무 많습니다");
        this.retryAfterSeconds = retryAfterSeconds;
    }
}
