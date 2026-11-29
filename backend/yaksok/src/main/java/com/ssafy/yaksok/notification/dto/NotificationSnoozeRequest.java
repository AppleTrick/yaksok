package com.ssafy.yaksok.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 기능: 복용 알림
 * 하는 일: 미루기 요청.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class NotificationSnoozeRequest {
    private long notificationId;
}
