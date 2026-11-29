package com.ssafy.yaksok.global.common.unit;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 기능: 사진 분석(옛 방식) 단위 환산
 * 하는 일: LLM 단위 환산 응답 그릇.
 *
 * LLM 단위 변환 응답 DTO
 */
@Data
public class UnitConversionResponse {

    private boolean success;

    private BigDecimal amount;

    private String unit;

    private String error;
}