package com.ssafy.yaksok.intake.dto;

import lombok.Data;

/**
 * 기능: 복용 기록
 * 하는 일: 먹음 표시 요청 (내 영양제 번호).
 */
@Data
public class IntakeCheckRequest {
    private Long supplementId; // userProduct.id
}
