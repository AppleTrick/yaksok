package com.ssafy.yaksok.global.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * 기능: 공통(오류)
 * 하는 일: 오류 코드·문구·HTTP 상태 목록. 화면은 code로 판단한다.
 */
@Getter
public enum ErrorCode {

    // AUTH
    AUTH_UNAUTHORIZED("AUTH_401", "인증이 필요합니다", HttpStatus.UNAUTHORIZED),
    AUTH_LOGIN_FAIL("AUTH_001", "이메일 또는 비밀번호가 올바르지 않습니다", HttpStatus.UNAUTHORIZED),
    AUTH_OAUTH_LOGIN_FAIL("AUTH_001", "카카오 로그인 id가 존재하지 않습니다.", HttpStatus.UNAUTHORIZED),

    // AUTH TOKEN
    AUTH_TOKEN_INVALID("AUTH_401_1", "유효하지 않은 토큰입니다", HttpStatus.UNAUTHORIZED),
    AUTH_TOKEN_EXPIRED("AUTH_401_2", "토큰이 만료되었습니다", HttpStatus.UNAUTHORIZED),
    AUTH_TOKEN_UNSUPPORTED("AUTH_401_3", "지원하지 않는 토큰입니다", HttpStatus.UNAUTHORIZED),
    AUTH_TOKEN_MALFORMED("AUTH_401_4", "토큰 형식이 올바르지 않습니다", HttpStatus.UNAUTHORIZED),
    AUTH_TOKEN_EMPTY("AUTH_401_5", "토큰이 존재하지 않습니다", HttpStatus.UNAUTHORIZED),

    // USER
    USER_NOT_FOUND("USER_404", "사용자를 찾을 수 없습니다", HttpStatus.NOT_FOUND),
    USER_DUPLICATE_EMAIL("USER_409", "이미 사용 중인 이메일입니다", HttpStatus.CONFLICT),
    USER_DUPLICATE_OAUTHID("USER_409", "이미 등록된 회원입니다.", HttpStatus.CONFLICT),

    // PRODUCT
    PRODUCT_NOT_FOUND("PRODUCT_404", "영양제를 찾을 수 없습니다", HttpStatus.NOT_FOUND),

    // USER_PRODUCT
    USER_PRODUCT_NOT_FOUND("USER_PRODUCT_404", "사용자 영양제를 찾을 수 없습니다", HttpStatus.NOT_FOUND),
    USER_PRODUCT_DUPLICATE_NICKNAME("USER_PRODUCT_409", "같은 이름으로 등록한 영양제가 있습니다", HttpStatus.CONFLICT),
    USER_PRODUCT_UNAUTHORIZED("USER_PRODUCT_403", "해당 영양제에 대한 권한이 없습니다", HttpStatus.FORBIDDEN),

    // NOTIFICATION
    NOTIFICATION_NOT_FOUND("NOTIFICATION_404", "알람을 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    NOTIFICATION_DUPLICATE_PRODUCT("NOTIFICATION_409", "이미 존재하는 알람입니다", HttpStatus.CONFLICT),

    // NOTIFICATION_SETTING
    NOTIFICATION_SETTING_NOT_FOUND("NOTIFICATION_404", "알람을 찾을 수 없습니다.", HttpStatus.NOT_FOUND),

    // NOTIFICATION_LOG
    NOTIFICATION_LOG_NOT_FOUND("NOTIFICATION_404", "알람을 찾을 수 없습니다.", HttpStatus.NOT_FOUND),

    // FCM_TOKEN
    FCM_TOKEN_NOT_FOUND("FCM_TOKEN_404", "사용자 fcm 토큰이 없습니다.", HttpStatus.NOT_FOUND),

    // DISEASE
    DISEASE_NOT_FOUND("DISEASE_404", "질병 정보를 찾을 수 없습니다", HttpStatus.NOT_FOUND),

    // ANALYZE
    ANALYZE_INVALID_IMAGE("ANALYZE_400", "JPEG, PNG, WebP 사진만 분석할 수 있습니다", HttpStatus.BAD_REQUEST),
    ANALYZE_BUSY("ANALYZE_503", "지금 분석 요청이 많아요. 잠시 뒤 다시 시도해 주세요", HttpStatus.SERVICE_UNAVAILABLE),
    ANALYZE_UNAVAILABLE("ANALYZE_502", "분석 서버에 연결할 수 없어요. 잠시 뒤 다시 시도해 주세요", HttpStatus.BAD_GATEWAY),

    // COMMON
    TOO_MANY_REQUESTS("COMMON_429", "요청이 너무 많아요. 잠시 뒤 다시 시도해 주세요", HttpStatus.TOO_MANY_REQUESTS),
    INVALID_REQUEST("COMMON_400", "요청 형식이 올바르지 않습니다", HttpStatus.BAD_REQUEST),
    INTERNAL_SERVER_ERROR("COMMON_500", "서버 오류가 발생했습니다", HttpStatus.INTERNAL_SERVER_ERROR);

    private final String code;
    private final String message;
    private final HttpStatus status;

    ErrorCode(String code, String message, HttpStatus status) {
        this.code = code;
        this.message = message;
        this.status = status;
    }
}