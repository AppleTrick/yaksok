package com.ssafy.yaksok.global.common.llm.parser;

import lombok.Getter;

/**
 * 기능: 공통(LLM)
 * 하는 일: LLM 응답을 JSON으로 못 읽었을 때의 예외. 원래 응답을 함께 남긴다.
 *
 * LLM 응답 파싱 실패 예외
 */
@Getter
public class LLMResponseParseException extends RuntimeException {

    private final String rawResponse;

    public LLMResponseParseException(String message, String rawResponse) {
        super(message);
        this.rawResponse = rawResponse;
    }

    public LLMResponseParseException(String message, String rawResponse, Throwable cause) {
        super(message, cause);
        this.rawResponse = rawResponse;
    }

    @Override
    public String toString() {
        return String.format(
                "LLMResponseParseException: %s\nRaw Response: %s",
                getMessage(),
                rawResponse != null && rawResponse.length() > 200
                        ? rawResponse.substring(0, 200) + "..."
                        : rawResponse
        );
    }
}