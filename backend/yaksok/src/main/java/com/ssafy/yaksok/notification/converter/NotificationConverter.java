package com.ssafy.yaksok.notification.converter;

import com.ssafy.yaksok.notification.dto.NotificationResponse;
import com.ssafy.yaksok.notification.entity.Notification;
import org.springframework.stereotype.Component;

/**
 * 기능: 복용 알림
 * 하는 일: 알림 엔티티를 응답 그릇으로 바꾼다.
 */
@Component
public class NotificationConverter {

    /** 알림 하나를 응답으로 */
    public NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getEnabled()
        );
    }
}
