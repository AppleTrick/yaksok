package com.ssafy.yaksok.global.handler;

import com.ssafy.yaksok.global.dto.ErrorResponse;
import com.ssafy.yaksok.global.exception.BusinessException;
import com.ssafy.yaksok.global.exception.ErrorCode;
import com.ssafy.yaksok.global.util.ResponseUtil;
import com.ssafy.yaksok.global.ratelimit.TooManyRequestsException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.async.AsyncRequestTimeoutException;
import java.io.IOException;

/**
 * 기능: 공통(오류)
 * 하는 일: 예외를 오류 응답으로 바꾼다. 요청 제한은 Retry-After를 붙이고, 끊긴 연결은 조용히 넘긴다.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** BusinessException을 그 오류 코드 응답으로 */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusiness(BusinessException e) {
        log.error(e.getMessage());
        return ResponseUtil.error(e.getErrorCode());
    }

    /** 요청 제한 초과를 429와 남은 초로 */
    @ExceptionHandler(TooManyRequestsException.class)
    public ResponseEntity<ErrorResponse> handleTooMany(TooManyRequestsException e) {
        return ResponseEntity.status(ErrorCode.TOO_MANY_REQUESTS.getStatus())
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(e.getRetryAfterSeconds()))
                .body(ErrorResponse.of(ErrorCode.TOO_MANY_REQUESTS));
    }

    // 잘못 보낸 요청까지 500으로 답하고 스택을 남기던 것을 400으로 나눈다
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentNotValidException.class,
            HandlerMethodValidationException.class, MissingServletRequestParameterException.class,
            MissingServletRequestPartException.class, MethodArgumentTypeMismatchException.class})
    /** 잘못된 요청 형식을 400으로 */
    public ResponseEntity<ErrorResponse> handleBadRequest(Exception e) {
        return ResponseUtil.error(ErrorCode.INVALID_REQUEST);
    }

    /** 없는 주소를 404로 */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Void> handleNotFound(NoResourceFoundException e) {
        return ResponseEntity.notFound().build();
    }

    /** 그 밖의 예외를 500으로 (끊긴 연결은 로그만) */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleException(Exception e) {
        // SSE 관련 연결 중단 예외는 무시하거나 낮은 레벨로 기록
        if (e instanceof IOException && e.getMessage() != null &&
                (e.getMessage().contains("Broken pipe") || e.getMessage().contains("중단되었습니다"))) {
            log.warn("SSE 클라이언트 연결 중단: {}", e.getMessage());
            return null; // 응답을 보내지 않음 (이미 끊겼으므로)
        }

        // SSE 타임아웃 예외 처리
        if (e instanceof AsyncRequestTimeoutException) {
            return null; // Spring이 기본적으로 처리하도록 둠
        }

        log.error(e.getMessage(), e);
        return ResponseUtil.error(ErrorCode.INTERNAL_SERVER_ERROR);
    }
}
