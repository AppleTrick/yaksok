package com.ssafy.yaksok.notification.dto;

import com.ssafy.yaksok.notification.enums.NotificationEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalTime;

/**
 * 기능: 복용 알림
 * 하는 일: 영양제 하나의 알림 정보 (요일 포함).
 */
@Getter
@AllArgsConstructor
@NoArgsConstructor
public class NotificationProductResponse {
    private Long id;
    private Long userId;
    private Long userProductId;
    private LocalTime intakeTime;
    private Boolean enabled;
    private NotificationEnums.Category category;
    private java.util.List<Integer> daysOfWeek;
}
