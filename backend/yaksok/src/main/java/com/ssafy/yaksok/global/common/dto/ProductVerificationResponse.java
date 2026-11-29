package com.ssafy.yaksok.global.common.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * 기능: 사진 분석(옛 방식)
 * 하는 일: LLM이 판단한 '실제 제품인가' 응답 그릇.
 * 연결: OcrAnalysisService (옛 방식 전용)
 *
 * LLM 제품 검증 응답 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductVerificationResponse {

    @JsonProperty("isValid")
    private boolean valid;
    private String reason;
}