package com.ssafy.yaksok.auth.controller;

import com.ssafy.yaksok.auth.client.KakaoOAuthClient;
import com.ssafy.yaksok.auth.dto.*;
import com.ssafy.yaksok.auth.service.AuthService;
import com.ssafy.yaksok.global.dto.ApiResponse;
import com.ssafy.yaksok.global.util.CookieUtil;
import com.ssafy.yaksok.global.util.OAuthResponseUtil;
import com.ssafy.yaksok.global.util.ResponseUtil;
import com.ssafy.yaksok.security.token.JwtTokenProvider;
import com.ssafy.yaksok.user.entity.User;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import com.ssafy.yaksok.global.ratelimit.RateLimiter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.Duration;

/**
 * 기능: 로그인·가입
 * 하는 일: 가입, 이메일 로그인, 카카오 로그인, 로그아웃 API. 토큰은 쿠키로 준다.
 * 연결: AuthService, CookieUtil, KakaoOAuthClient, RateLimiter(로그인 시도 제한). 화면 features/login·signup
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final KakaoOAuthClient kakaoOAuthClient;
    private final AuthService authService;
    private final JwtTokenProvider jwtTokenProvider;
    private final CookieUtil cookieUtil;
    private final RateLimiter rateLimiter;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    // 회원가입
    @PostMapping("/signup")
    public ResponseEntity<ApiResponse<Void>> signup(
            @jakarta.validation.Valid @RequestBody SignupRequest request
    ) {

        authService.signUp(request);
        return ResponseUtil.ok();
    }

    // 카카오 회원가입 로그인 시 사용자가 없다면 그냥 회원가입 시켜버리기.
//    @PostMapping("/oauth/signup")
//    public ResponseEntity<ApiResponse<Void>> oauthSignup(
//            @RequestBody KakaoRequest request
//    ) {
//        KakaoUserInfo userInfo =
//                kakaoOAuthClient.getUserInfo(request.getAccessToken());
//
//        authService.kakaoSignUp(userInfo);
//        return ResponseUtil.ok();
//    }

    // 로그인
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @RequestBody LoginRequest request
    ) {
        rateLimiter.check("login", request.getEmail(), 10, Duration.ofSeconds(30));
        User user = authService.login(request);
        String accessToken = jwtTokenProvider.createAccessToken(user.getId());

        return ResponseUtil.okWithCookies(
                new LoginResponse(user.getName()),
                cookieUtil.createAccessToken(accessToken)
        );
    }

    // 카카오 로그인
    @GetMapping("/oauth/login")
    public ResponseEntity<Void> oauthLogin(
            @RequestParam String code, HttpServletResponse response
    ) throws IOException {
        KakaoUserInfo userInfo =
                kakaoOAuthClient.getUserInfo(kakaoOAuthClient.getAccessToken(code));

        User user = authService.KakaoLogin(userInfo);
        String accessToken = jwtTokenProvider.createAccessToken(user.getId());

        return OAuthResponseUtil.redirectWithCookies(frontendUrl, cookieUtil.createAccessToken(accessToken));
    }

    // 로그아웃
    @GetMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout() {
        return ResponseUtil.okWithCookies(
                cookieUtil.deleteAccessToken()
        );
    }
}
