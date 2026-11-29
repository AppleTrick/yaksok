package com.ssafy.yaksok.notification.dto;

import com.ssafy.yaksok.notification.enums.NotificationEnums;
import lombok.Getter;
import java.time.LocalTime;

/**
 * 기능: 복용 알림
 * 하는 일: 알림 만들기 요청.
 */
@Getter
public class NotificationRequest {
    long userProductId;
    String nickname;
    LocalTime intakeTime;
    NotificationEnums.Category category;
}
