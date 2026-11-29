package com.ssafy.yaksok.auth.dto;

import lombok.Getter;
import lombok.Setter;

/**
 * 기능: 로그인·가입
 * 하는 일: 이메일 로그인 요청.
 */
@Getter
@Setter
public class LoginRequest {
    private String email;
    private String password;
}
