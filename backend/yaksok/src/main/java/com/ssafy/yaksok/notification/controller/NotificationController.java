package com.ssafy.yaksok.notification.controller;

import com.ssafy.yaksok.global.dto.ApiResponse;
import com.ssafy.yaksok.global.exception.BusinessException;
import com.ssafy.yaksok.global.exception.ErrorCode;
import com.ssafy.yaksok.global.util.ResponseUtil;
import com.ssafy.yaksok.notification.dto.*;
import com.ssafy.yaksok.notification.infrastructure.fcm.token.FcmTokenRequest;
import com.ssafy.yaksok.notification.infrastructure.fcm.token.FcmTokenService;
import com.ssafy.yaksok.notification.service.NotificationService;
import com.ssafy.yaksok.notification.service.SseService;
import com.ssafy.yaksok.security.principal.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 기능: 복용 알림
 * 하는 일: 알림 API. 실시간 연결(SSE), 알림 만들기·고치기·지우기, 먹음·미루기, 방해금지 시간, 푸시 토큰.
 * 연결: NotificationService, SseService, FcmTokenService. 화면 features/alarms, home, notification
 * 주의: GET /test는 시험 알림을 보내는 주소다. 푸시 토큰 API는 운영에서 꺼 둔 FCM용이다
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/notification")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final FcmTokenService fcmTokenService;
    private final SseService sseService;

    /** 앱을 연 동안 알림을 받을 실시간 연결(SSE)을 연다 */
    @GetMapping(value = "/subscribe", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribe(@AuthenticationPrincipal UserPrincipal userPrincipal,
            jakarta.servlet.http.HttpServletResponse response) {
        response.setHeader("X-Accel-Buffering", "no");
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("Connection", "keep-alive");
        response.setHeader("Content-Encoding", "identity"); // Gzip 압축 방지 (버퍼링 원인)
        if (userPrincipal == null) {
            log.error("SSE 구독 실패: 인증 정보가 없습니다.");
            throw new BusinessException(ErrorCode.AUTH_TOKEN_EMPTY);
        }
        log.info("SSE 구독 요청: userId={}", userPrincipal.getUserId());
        return sseService.subscribe(userPrincipal.getUserId());
    }

    /** 지금 실시간 연결이 있는지 */
    @GetMapping("/sse-status")
    public ResponseEntity<ApiResponse<Boolean>> getSseStatus(@AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseUtil.ok(sseService.isUserConnected(userPrincipal.getUserId()));
    }

    /** 알림을 만든다 */
    @PostMapping("/")
    public ResponseEntity<ApiResponse<NotificationResponse>> createNotification(
            @RequestBody NotificationRequest notificationRequest,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseUtil.ok(notificationService.createNotification(userPrincipal.getUserId(), notificationRequest));
    }



    /** 알림 켜기·끄기 */
    @PutMapping("/enable/toggle")
    public ResponseEntity<ApiResponse<NotificationEnableToggleResponse>> enableToggleNotification(
            @RequestBody NotificationIdRequest request, @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseUtil.ok(
                notificationService.enableToggleNotification(userPrincipal.getUserId(), request.getNotificationId()));
    }

    /** 먹음 표시를 켜고 끈다 */
    @PutMapping("/taken/toggle")
    public ResponseEntity<ApiResponse<NotificationTakenToggleResponse>> takenToggleNotification(
            @RequestBody NotificationIdRequest request, @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseUtil.ok(
                notificationService.takenToggleNotification(userPrincipal.getUserId(), request.getNotificationId()));
    }

    /** 먹음으로 표시하고 미루기를 지운다 */
    @PutMapping("/taken")
    public ResponseEntity<ApiResponse<NotificationTakenToggleResponse>> takenNotification(
            @RequestBody NotificationIdRequest request, @AuthenticationPrincipal UserPrincipal userPrincipal) {
        notificationService.clearSnooze(userPrincipal.getUserId(), request.getNotificationId());
        return ResponseUtil.ok(notificationService.intake(userPrincipal.getUserId(), request.getNotificationId()));
    }

    /** 내 알림 전체 */
    @GetMapping("/info")
    public ResponseEntity<ApiResponse<NotificationListResponse>> getUsersNotification(
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseUtil.ok(notificationService.getUserNotification(userPrincipal.getUserId()));
    }

    /** 영양제 하나의 알림 */
    @GetMapping("/info/{userProductId}")
    public ResponseEntity<ApiResponse<NotificationProductResponse>> getUserProductNotification(
            @PathVariable Long userProductId, @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseUtil.ok(notificationService.getUserProductNotification(
                userPrincipal.getUserId(), userProductId));
    }

    /** 알림 시각·식전후·요일을 고친다 */
    @PutMapping("/edit")
    public ResponseEntity<ApiResponse<NotificationResponse>> editNotification(
            @jakarta.validation.Valid @RequestBody NotificationEditRequest notificationEditRequest,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseUtil
                .ok(notificationService.editNotification(userPrincipal.getUserId(), notificationEditRequest));
    }

    /** 10분 뒤 다시 알리게 미룬다 */
    @PutMapping("/snooze")
    public ResponseEntity<ApiResponse<Void>> snoozeNotification(
            @RequestBody NotificationSnoozeRequest request, @AuthenticationPrincipal UserPrincipal userPrincipal) {
        log.info(String.valueOf(request.getNotificationId()));
        notificationService.snoozeNotification(userPrincipal.getUserId(), request.getNotificationId());
        return ResponseUtil.ok();
    }

    /** 방해금지 시간 조회 */
    @GetMapping("/setting")
    public ResponseEntity<ApiResponse<NotificationSettingResponse>> getNotificationSetting(
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseUtil.ok(notificationService.getNotificationSetting(userPrincipal.getUserId()));
    }

    /** 방해금지 시간 저장 (없으면 만들고 있으면 고침) */
    @PostMapping("/setting")
    public ResponseEntity<ApiResponse<NotificationSettingResponse>> createNotificationSetting(
            @RequestBody NotificationSettingRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseUtil.ok(notificationService.saveNotificationSetting(
                userPrincipal.getUserId(), request.getQuietStart(), request.getQuietEnd(), true));
    }

    /** 방해금지 시간 고치기 */
    @PutMapping("/setting")
    public ResponseEntity<ApiResponse<NotificationSettingResponse>> editNotificationSetting(
            @RequestBody NotificationSettingEditRequest request, @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseUtil.ok(notificationService.saveNotificationSetting(
                userPrincipal.getUserId(), request.getQuietStart(), request.getQuietEnd(), request.isEnabled()));
    }

    /** 알림을 지운다 */
    @DeleteMapping("/delete")
    public ResponseEntity<ApiResponse<Void>> deleteNotification(
            @RequestParam long notificationId, @AuthenticationPrincipal UserPrincipal userPrincipal) {
        notificationService.deleteNotification(userPrincipal.getUserId(), notificationId);
        return ResponseUtil.ok();
    }

    /** 푸시 토큰 저장 (FCM, 운영에서 꺼 둠) */
    @PostMapping("/token")
    public ResponseEntity<ApiResponse<Void>> createToken(
            @RequestBody FcmTokenRequest request, @AuthenticationPrincipal UserPrincipal userPrincipal) {
        log.info("FCM 토큰 등록/갱신 요청 수신: userId={}, platform={}", userPrincipal.getUserId(), request.getDeviceType());
        fcmTokenService.createOrUpdateFcmToken(userPrincipal.getUserId(), request);
        return ResponseUtil.ok();
    }

    /** 푸시 토큰이 있는지 확인 (FCM, 운영에서 꺼 둠) */
    @GetMapping("/verify")
    public ResponseEntity<ApiResponse<Void>> checkToken(
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        fcmTokenService.verifyFcmToken(userPrincipal.getUserId());
        return ResponseUtil.ok();
    }

    /** 실시간 연결로 시험 알림을 하나 보낸다 */
    @GetMapping("/test")
    public ResponseEntity<ApiResponse<Void>> testNotification(
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        log.info("SSE 테스트 알림 발송 요청: userId={}", userPrincipal.getUserId());
        sseService.sendNotification(userPrincipal.getUserId(),
                new SseNotificationResponse(
                        java.util.Arrays.asList(0L),
                        java.util.Arrays.asList(0L),
                        "테스트 알림입니다! 실시간 연결이 확인되었습니다.",
                        "TEST"));
        return ResponseUtil.ok();
    }
}
