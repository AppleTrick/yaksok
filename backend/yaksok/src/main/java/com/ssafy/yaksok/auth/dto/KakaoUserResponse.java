package com.ssafy.yaksok.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 기능: 로그인(카카오, 운영에서 꺼 둠)
 * 하는 일: 카카오 사용자 정보 응답 그릇.
 */
@Getter
@NoArgsConstructor
public class KakaoUserResponse {

    private Long id;

    @JsonProperty("kakao_account")
    private KakaoAccount kakaoAccount;

    @Getter
    @NoArgsConstructor
    public static class KakaoAccount {

        private String email;

        private Profile profile;
    }

    @Getter
    @NoArgsConstructor
    public static class Profile {

        private String nickname;
    }
}


