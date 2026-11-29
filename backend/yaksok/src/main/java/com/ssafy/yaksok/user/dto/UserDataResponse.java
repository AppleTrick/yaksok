package com.ssafy.yaksok.user.dto;

import com.ssafy.yaksok.user.enums.UserEnums;
import lombok.Builder;
import lombok.Getter;

/**
 * 기능: 계정
 * 하는 일: 내 기본 정보 (이메일, 이름, 나이대, 성별).
 */
@Getter
public class UserDataResponse {
    private String email;
    private String name;
    private UserEnums.AgeGroup ageGroup;
    private UserEnums.Gender gender;

    @Builder
    public UserDataResponse(String email, String name, UserEnums.AgeGroup ageGroup, UserEnums.Gender gender) {
        this.email = email;
        this.name = name;
        this.ageGroup = ageGroup;
        this.gender = gender;
    }
}
