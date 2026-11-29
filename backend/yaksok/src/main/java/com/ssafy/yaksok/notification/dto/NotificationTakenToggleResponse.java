package com.ssafy.yaksok.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 기능: 복용 알림
 * 하는 일: 먹음 표시 결과.
 */
@Getter
@AllArgsConstructor
public class NotificationTakenToggleResponse {
    private long notification_id;
    private boolean isTaken;
}