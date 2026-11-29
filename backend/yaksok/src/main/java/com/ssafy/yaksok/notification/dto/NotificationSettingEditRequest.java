package com.ssafy.yaksok.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalTime;

/**
 * 기능: 복용 알림
 * 하는 일: 방해금지 시간 고치기 요청.
 */
@Getter
@AllArgsConstructor
public class NotificationSettingEditRequest {
    private long notificationId;
    private LocalTime quietStart;
    private LocalTime quietEnd;
    private boolean enabled;
}
