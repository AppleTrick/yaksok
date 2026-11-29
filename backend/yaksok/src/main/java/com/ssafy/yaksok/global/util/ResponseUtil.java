package com.ssafy.yaksok.global.util;

import com.ssafy.yaksok.global.dto.ApiResponse;
import com.ssafy.yaksok.global.dto.ErrorResponse;
import com.ssafy.yaksok.global.exception.ErrorCode;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;

/**
 * 기능: 공통(응답)
 * 하는 일: 성공·오류 응답을 만드는 도우미.
 */
public class ResponseUtil {

    private ResponseUtil() {}

    /** 데이터를 담은 성공 응답 */
    public static <T> ResponseEntity<ApiResponse<T>> ok(T data) {
        return ResponseEntity.ok(ApiResponse.success(data));
    }

    /** 데이터 없는 성공 응답 */
    public static ResponseEntity<ApiResponse<Void>> ok() {
        return ResponseEntity.ok(ApiResponse.success());
    }

    /** 쿠키를 붙인 성공 응답 (데이터 없음) */
    public static ResponseEntity<ApiResponse<Void>> okWithCookies(
            ResponseCookie... cookies
    ) {
        HttpHeaders headers = new HttpHeaders();
        for (ResponseCookie cookie : cookies) {
            headers.add(HttpHeaders.SET_COOKIE, cookie.toString());
        }

        return ResponseEntity
                .ok()
                .headers(headers)
                .body(ApiResponse.success());
    }

    /** 데이터와 쿠키를 붙인 성공 응답 */
    public static <T> ResponseEntity<ApiResponse<T>> okWithCookies(
            T data,
            ResponseCookie... cookies
    ) {
        HttpHeaders headers = new HttpHeaders();
        for (ResponseCookie cookie : cookies) {
            headers.add(HttpHeaders.SET_COOKIE, cookie.toString());
        }

        return ResponseEntity
                .ok()
                .headers(headers)
                .body(ApiResponse.success(data));
    }

    /** 오류 코드 응답 */
    public static ResponseEntity<ErrorResponse> error(ErrorCode errorCode) {
        return ResponseEntity
                .status(errorCode.getStatus())
                .body(ErrorResponse.of(errorCode));
    }
}
