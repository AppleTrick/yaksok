package com.ssafy.yaksok.notification.dto;

import com.ssafy.yaksok.notification.entity.NotificationSetting;

import java.time.LocalTime;

/**
 * 기능: 복용 알림
 * 하는 일: 방해금지 시간 응답. 설정이 없으면 '꺼짐, 22:00~07:00'.
 */
public record NotificationSettingResponse(LocalTime quietStart, LocalTime quietEnd, boolean enabled) {

    /** 저장된 설정을 응답으로 */
    public static NotificationSettingResponse from(NotificationSetting s) {
        return new NotificationSettingResponse(s.getQuietStart(), s.getQuietEnd(), s.getEnabled());
    }

    /** 설정이 없을 때의 기본값 (꺼짐, 22:00~07:00) */
    public static NotificationSettingResponse off() {
        return new NotificationSettingResponse(LocalTime.of(22, 0), LocalTime.of(7, 0), false);
    }
}
