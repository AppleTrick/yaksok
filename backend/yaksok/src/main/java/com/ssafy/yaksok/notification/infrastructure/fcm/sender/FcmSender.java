package com.ssafy.yaksok.notification.infrastructure.fcm.sender;

import com.google.firebase.messaging.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 기능: 복용 알림(푸시, 운영에서 꺼 둠)
 * 하는 일: FCM으로 웹 푸시를 보낸다. 실패한 토큰은 끈다.
 * 연결: NotificationService.deliver
 * 주의: 안드로이드 발송(sendAndroid)은 쓰는 곳이 없다
 */
@Slf4j
@Component
@lombok.RequiredArgsConstructor
public class FcmSender {

        private final com.ssafy.yaksok.notification.infrastructure.fcm.token.FcmTokenService fcmTokenService;

        /**
         * 웹용 FCM 발송 (Bundling 지원 및 Data-only)
         */
        public boolean sendWeb(String token, String title, String body, List<Long> notificationIds,
                        List<Long> userProductIds) {
                if (com.google.firebase.FirebaseApp.getApps().isEmpty()) {
                        log.warn("FCM 비활성화 상태 - 푸시 알림 전송 건너뜀 (notificationIds={})", notificationIds);
                        return false;
                }
                String idsStr = notificationIds.stream().map(String::valueOf).collect(Collectors.joining(","));
                String productIdsStr = userProductIds.stream().map(String::valueOf).collect(Collectors.joining(","));

                Message message = Message.builder()
                                .setToken(token)
                                .putData("title", title)
                                .putData("body", body)
                                .putData("notificationIds", idsStr)
                                .putData("userProductIds", productIdsStr)
                                .putData("timestamp", String.valueOf(System.currentTimeMillis()))
                                .setWebpushConfig(WebpushConfig.builder()
                                                .putHeader("Urgency", "high")
                                                .putHeader("TTL", "3600")
                                                .build())
                                .setAndroidConfig(AndroidConfig.builder()
                                                .setPriority(AndroidConfig.Priority.HIGH)
                                                .build())
                                .build();

                log.info("FCM 웹 푸시(Bundling) 전송 시도: ids={}", idsStr);
                addCallback(FirebaseMessaging.getInstance().sendAsync(message), token, "Web", notificationIds.get(0));
                return true;
        }

        /** 안드로이드 푸시 (쓰는 곳 없음) */
        public void sendAndroid(String token, String title, String body) {
                if (com.google.firebase.FirebaseApp.getApps().isEmpty()) {
                        log.warn("FCM 비활성화 상태 - Android 푸시 알림 전송 건너뜀");
                        return;
                }
                Message message = Message.builder()
                                .setToken(token)
                                .setNotification(Notification.builder()
                                                .setTitle(title)
                                                .setBody(body)
                                                .build())
                                .setAndroidConfig(AndroidConfig.builder()
                                                .setPriority(AndroidConfig.Priority.HIGH)
                                                .build())
                                .build();

                FirebaseMessaging.getInstance().sendAsync(message);
        }

        /** 발송 결과를 기다려 실패한 토큰을 끈다 */
        private void addCallback(com.google.api.core.ApiFuture<String> future, String token, String platform,
                        Long firstId) {
                future.addListener(() -> {
                        try {
                                String messageId = future.get();
                                log.info("FCM {} 전송 성공: messageId={}, firstNotificationId={}", platform,
                                                messageId,
                                                firstId);
                        } catch (Exception e) {
                                log.error("FCM {} 전송 실패: firstNotificationId={}, error={}", platform, firstId,
                                                e.getMessage());
                                if (e.getCause() instanceof FirebaseMessagingException fme
                                                && (fme.getMessagingErrorCode() == MessagingErrorCode.UNREGISTERED
                                                || fme.getMessagingErrorCode() == MessagingErrorCode.INVALID_ARGUMENT)) {
                                        fcmTokenService.deactivateToken(token);
                                }
                        }
                }, Runnable::run);
        }
}
