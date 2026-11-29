package com.ssafy.yaksok.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * 기능: 로그인(카카오, 운영에서 꺼 둠)
 * 하는 일: 카카오 토큰 응답 그릇.
 */
@Data
public class KakaoTokenResponse {
    @JsonProperty("access_token")
    private String accessToken;

    @JsonProperty("refresh_token")
    private String refreshToken;

    @JsonProperty("expires_in")
    private int expiresIn;
}
