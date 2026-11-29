package com.ssafy.yaksok.global.util;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;

/**
 * 기능: 로그인(카카오, 운영에서 꺼 둠)
 * 하는 일: 쿠키를 붙여 화면 주소로 돌려보내는 응답.
 */
public class OAuthResponseUtil {

    private OAuthResponseUtil() {}

    /** 쿠키를 붙여 다른 주소로 보낸다 */
    public static ResponseEntity<Void> redirectWithCookies(
            String location,
            ResponseCookie... cookies
    ) {
        HttpHeaders headers = new HttpHeaders();
        for (ResponseCookie cookie : cookies) {
            headers.add(HttpHeaders.SET_COOKIE, cookie.toString());
        }
        headers.add(HttpHeaders.LOCATION, location);

        return ResponseEntity
                .status(302)
                .headers(headers)
                .build();
    }
}

