package com.ssafy.yaksok.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 기능: 복용 알림
 * 하는 일: 알림 하나 응답.
 */
@Getter
@AllArgsConstructor
public class NotificationResponse {
    long notificationId;
    boolean enable;
}
