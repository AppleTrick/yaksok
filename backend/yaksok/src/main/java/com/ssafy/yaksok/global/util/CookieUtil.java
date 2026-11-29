package com.ssafy.yaksok.global.util;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * 기능: 인증
 * 하는 일: 토큰 쿠키를 만들고 지운다 (HttpOnly, SameSite=Lax, Secure는 설정).
 * 주의: 리프레시 토큰 쿠키 메서드는 쓰는 곳이 없다
 */
@Component
public class CookieUtil {

    private final boolean secure;

    public CookieUtil(@Value("${cookie.secure}") boolean secure) {
        this.secure = secure;
    }

    private static final String ACCESS_TOKEN = "ACCESS_TOKEN";
    private static final String REFRESH_TOKEN = "REFRESH_TOKEN";

    //쿠키 만들기

    /** 액세스 토큰 쿠키 */
    public ResponseCookie createAccessToken(String token) {
        return ResponseCookie.from(ACCESS_TOKEN, token)
                .httpOnly(true)
                .secure(secure)      //환경별 적용
                .path("/")
                .maxAge(60 * 60)
                .sameSite("Lax")       // 화면과 API가 같은 도메인이라 None이 필요 없다 (CSRF 차단)
                .build();
    }

    /** 리프레시 토큰 쿠키 (쓰는 곳 없음) */
    public ResponseCookie createRefreshToken(String token) {
        return ResponseCookie.from(REFRESH_TOKEN, token)
                .httpOnly(true)
                .secure(secure)
                .path("/")
                .maxAge(60 * 60 * 24 * 7)
                .sameSite("Lax")       // 화면과 API가 같은 도메인이라 None이 필요 없다 (CSRF 차단)
                .build();
    }

    //쿠키 지우기

    /** 액세스 토큰 쿠키 지우기 */
    public ResponseCookie deleteAccessToken() {
        return ResponseCookie.from(ACCESS_TOKEN, "")
                .secure(secure)
                .path("/")
                .maxAge(0)
                .sameSite("Lax")       // 화면과 API가 같은 도메인이라 None이 필요 없다 (CSRF 차단)
                .build();
    }

    /** 리프레시 토큰 쿠키 지우기 (쓰는 곳 없음) */
    public ResponseCookie deleteRefreshToken() {
        return ResponseCookie.from(REFRESH_TOKEN, "")
                .secure(secure)
                .path("/")
                .maxAge(0)
                .sameSite("Lax")       // 화면과 API가 같은 도메인이라 None이 필요 없다 (CSRF 차단)
                .build();
    }
}
