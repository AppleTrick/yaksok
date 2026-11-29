package com.ssafy.yaksok.security.handler;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 기능: 인증
 * 하는 일: 로그인하지 않았을 때 401을 JSON으로 돌려준다.
 */
@Component
public class AuthenticationEntryPointImpl
        implements AuthenticationEntryPoint {

    /** 로그인 필요 응답을 쓴다 */
    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException
    ) throws IOException {

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.getWriter().write("{\"message\":\"Unauthorized\"}");
    }
}

