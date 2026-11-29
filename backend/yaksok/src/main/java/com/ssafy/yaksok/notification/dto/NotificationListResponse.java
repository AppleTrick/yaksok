package com.ssafy.yaksok.notification.dto;

import com.ssafy.yaksok.notification.entity.Notification;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/**
 * 기능: 복용 알림
 * 하는 일: 내 알림 목록 응답.
 */
@Getter
@AllArgsConstructor
public class NotificationListResponse {
    List<Notification> notifications;
}
