package com.ssafy.yaksok.product.dto;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 기능: 내 영양제
 * 하는 일: DB 제품을 내 영양제로 등록하는 요청 (제품 번호, 이름, 하루 횟수, 복용 시각).
 *
 * 영양제 등록 요청 DTO
 */
@Getter
@Setter
public class RegisterUserProductRequest {

    private Long productId; // 제품 ID
    private String nickname; // 사용자 지정 이름
    private Integer dailyDose; // 하루 복용 횟수
    private BigDecimal doseAmount; // 1회 복용량
    private String doseUnit; // 단위
    private String intakeTime; // 섭취 시간 (HH:mm)
    private String intakeCategory; // 섭취 카테고리 (식전, 식후 등)
}
