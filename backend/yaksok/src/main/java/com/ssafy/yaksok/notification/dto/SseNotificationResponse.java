package com.ssafy.yaksok.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.util.List;

/**
 * 기능: 복용 알림
 * 하는 일: 실시간 연결로 보내는 알림 내용 (알림 번호들, 영양제 번호들, 문구, 종류).
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class SseNotificationResponse {
    private List<Long> notificationIds;
    private List<Long> userProductIds;
    private String message;
    private String action; // "MEDICATION", "TEST" 등
}
