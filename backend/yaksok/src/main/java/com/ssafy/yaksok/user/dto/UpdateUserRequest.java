package com.ssafy.yaksok.user.dto;

import lombok.Data;
import java.util.List;

/**
 * 기능: 계정
 * 하는 일: 정보 수정 요청 (이름, 나이대, 성별, 질환 번호).
 *
 * 유저 정보 수정 요청 DTO
 */
@Data
public class UpdateUserRequest {
    private String name;           // 닉네임
    private String ageGroup;       // "TEN", "TWENTY", "THIRTY", ...
    private String gender;         // "MALE", "FEMALE"
    private List<Long> diseaseIds; // 질병 ID 목록
}