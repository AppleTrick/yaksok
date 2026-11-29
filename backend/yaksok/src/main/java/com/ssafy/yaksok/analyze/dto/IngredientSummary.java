package com.ssafy.yaksok.analyze.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 기능: 과다 섭취 판단
 * 하는 일: 성분별로 더한 하루 섭취량과 범위. DB 조회 결과를 그대로 담는다.
 * 연결: OverdoseRepository 쿼리가 만든다
 *
 * 성분별 합산 결과 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IngredientSummary {
    private Long ingredientId;
    private String ingredientName;
    private Double totalAmount; // 합산된 일일 섭취량
    private String unit; // 단위
    private Double maxIntakeValue; // 권장 최대 섭취량
    private Double minIntakeValue; // 권장 최소 섭취량
}
