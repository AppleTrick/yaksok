package com.ssafy.yaksok.security.handler;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 기능: 인증
 * 하는 일: 권한이 없을 때 403을 JSON으로 돌려준다.
 */
@Component
public class AccessDeniedHandlerImpl
        implements AccessDeniedHandler {

    /** 권한 없음 응답을 쓴다 */
    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException
    ) throws IOException {

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json");
        response.getWriter().write("{\"message\":\"Forbidden\"}");
    }
}

