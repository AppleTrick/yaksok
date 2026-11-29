package com.ssafy.yaksok.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalTime;

/**
 * 기능: 복용 알림
 * 하는 일: 방해금지 시간 저장 요청.
 */
@Getter
@AllArgsConstructor
public class NotificationSettingRequest {
    private LocalTime quietStart;
    private LocalTime quietEnd;
}
