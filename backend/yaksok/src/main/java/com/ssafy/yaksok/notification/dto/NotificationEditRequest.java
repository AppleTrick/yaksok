package com.ssafy.yaksok.notification.dto;

import com.ssafy.yaksok.notification.enums.NotificationEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalTime;

/**
 * 기능: 복용 알림
 * 하는 일: 알림 고치기 요청 (시각, 식전후, 요일 1~7).
 */
@Getter
@AllArgsConstructor
public class NotificationEditRequest {
    private long notificationId;
    private long userProductId;
    private LocalTime intakeTime;
    private NotificationEnums.Category category;
    private java.util.List<@jakarta.validation.constraints.Min(1) @jakarta.validation.constraints.Max(7) Integer> daysOfWeek;
}
