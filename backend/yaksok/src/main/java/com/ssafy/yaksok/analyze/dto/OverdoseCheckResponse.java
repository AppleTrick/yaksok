package com.ssafy.yaksok.analyze.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 기능: 과다 섭취 판단
 * 하는 일: 과다 섭취 API 응답. 주의·위험 개수와 성분별 결과.
 * 연결: OverdoseCheckService
 *
 * 과복용 체크 API 응답 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OverdoseCheckResponse {
    private Long userId; // 사용자 ID
    private boolean hasAnyOverdose; // 하나라도 과복용인지
    private int overdoseCount; // 식약처 범위를 넘은 성분 개수 (주의)
    private int dangerCount; // 상한섭취량을 넘은 성분 개수 (위험)
    private int totalIngredientCount; // 전체 성분 개수
    private List<IngredientOverdoseResult> results; // 성분별 결과
}
