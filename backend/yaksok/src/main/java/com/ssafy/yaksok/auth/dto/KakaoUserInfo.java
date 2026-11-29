package com.ssafy.yaksok.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 기능: 로그인(카카오, 운영에서 꺼 둠)
 * 하는 일: 카카오 사용자 정보 중 쓰는 것만 (번호, 이메일, 이름).
 */
@Getter
@AllArgsConstructor
public class KakaoUserInfo {
    private String kakaoId;
    private String email;
    private String nickname;
}
