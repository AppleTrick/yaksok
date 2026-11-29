package com.ssafy.yaksok.notification.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 기능: 복용 알림
 * 하는 일: 알림 번호만 담은 요청.
 */
@Getter
@NoArgsConstructor
public class NotificationIdRequest {
    private long notificationId;
}
