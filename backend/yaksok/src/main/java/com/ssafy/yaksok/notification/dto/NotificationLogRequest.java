package com.ssafy.yaksok.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalTime;

/**
 * 기능: (안 쓰임) 알림 기록 요청
 * 하는 일: 알림 기록 요청 그릇.
 * 주의: 어디에서도 쓰지 않는다 (FEATURES.md 문제 목록)
 */
@Getter
@AllArgsConstructor
public class NotificationLogRequest {
    private Long userId;
    private Long productId;
    private String notificationType;
    private LocalTime sentAt;
}
