package com.ssafy.yaksok.analyze.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 기능: 과다 섭취 판단
 * 하는 일: 성분 하나의 하루 섭취량, 식약처 범위, 상한섭취량, 주의·위험 여부.
 * 연결: OverdoseCheckService가 만든다
 *
 * 성분별 과복용 판단 결과 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IngredientOverdoseResult {
    private Long ingredientId; // 성분 ID
    private String ingredientName; // 성분명
    private Double totalAmount; // 총 섭취량
    private Double maxIntakeValue; // 최대 섭취 기준
    private Double minIntakeValue; // 권장 섭취량
    private String unit; // 단위
    private boolean isOverdose; // 식약처 고시 일일섭취량 범위를 넘음 (주의)
    private Double upperLimit; // 상한섭취량, 2025 한국인 영양소 섭취기준 (없으면 null)
    private boolean isDanger; // 상한섭취량을 넘음 (위험)
}
