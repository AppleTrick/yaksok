package com.ssafy.yaksok.global.common.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * 기능: 사진 분석(옛 방식)
 * 하는 일: LLM이 추천한 복용 시간 응답 그릇.
 * 연결: OcrAnalysisService.fetchIntakeTime (옛 방식 전용)
 *
 * 영양제 섭취 시간 추천 응답 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class IntakeTimeResponse {
    private String intakeTime; // HH:mm:ss 형식 (예: "08:00:00")
    private String category; // BEFOREMEAL, AFTERMEAL, BEFORESLEEP
}
