package com.ssafy.yaksok.global.common.llm;

import lombok.Getter;

/**
 * 기능: 공통(LLM)
 * 하는 일: LLM 호출 실패 예외. 어느 프롬프트였는지 함께 남긴다.
 *
 * LLM 서비스 예외
 */
@Getter
public class LLMServiceException extends RuntimeException {

    private final String templateName;

    public LLMServiceException(String message, String templateName) {
        super(message);
        this.templateName = templateName;
    }

    public LLMServiceException(String message, String templateName, Throwable cause) {
        super(message, cause);
        this.templateName = templateName;
    }

    @Override
    public String toString() {
        return String.format(
                "LLMServiceException: %s (Template: %s)",
                getMessage(),
                templateName
        );
    }
}