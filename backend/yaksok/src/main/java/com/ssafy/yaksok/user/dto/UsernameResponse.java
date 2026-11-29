package com.ssafy.yaksok.user.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 기능: 계정
 * 하는 일: 이름만 담은 응답 (홈 인사말용).
 */
@Getter
@AllArgsConstructor
public class UsernameResponse {
    private String name;
}

