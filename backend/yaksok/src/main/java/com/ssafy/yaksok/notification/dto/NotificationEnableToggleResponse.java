package com.ssafy.yaksok.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 기능: 복용 알림
 * 하는 일: 켜기·끄기 결과.
 */
@Getter
@AllArgsConstructor
public class NotificationEnableToggleResponse {
    private long notification_id;
    private boolean enable;
}
