package com.ssafy.yaksok.analyze.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 기능: 과다 섭취 판단
 * 하는 일: 새 제품을 더했을 때 미리 계산하는 요청 (제품 번호, 하루 횟수).
 * 연결: OverdoseController /simulate
 *
 * 시뮬레이션 요청 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SimulationProductRequest {
    private Long productId; // 제품 ID
    private Integer dailyDose; // 일일 복용 횟수
}
