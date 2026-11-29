package com.ssafy.yaksok.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 기능: 로그인·가입
 * 하는 일: 로그인 응답. 화면에 쓸 이름만 준다 (토큰은 쿠키로).
 */
@Getter
@AllArgsConstructor
public class LoginResponse {
    private String name;
}

