package com.ssafy.yaksok.auth.dto;

import lombok.Getter;

/**
 * 기능: 로그인(카카오, 운영에서 꺼 둠)
 * 하는 일: 카카오 인가 코드 요청 그릇.
 */
@Getter
public class KakaoRequest {

    private String code;
}

