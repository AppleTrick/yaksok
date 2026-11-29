package com.ssafy.yaksok.security.contants;

/**
 * 기능: 인증
 * 하는 일: 로그인 없이 여는 주소 목록.
 * 연결: SecurityConfig
 * 주의: 폴더 이름 오타 contants (constants)
 */
public final class SecurityUrls {
    private SecurityUrls() {
    }

    public static final String[] PUBLIC = {
            "/api/v1/auth",
            "/api/v1/auth/**",
            "/swagger-ui/**",
            "/v3/api-docs/**",
            "/favicon.ico",
            "/error"
    };
}
