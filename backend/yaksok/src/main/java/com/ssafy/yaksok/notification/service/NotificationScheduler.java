package com.ssafy.yaksok.notification.service;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import lombok.RequiredArgsConstructor;

import java.time.LocalDateTime;

/**
 * 기능: 복용 알림
 * 하는 일: 매분 알림 처리를 부른다. ShedLock으로 한 곳에서만 돈다.
 * 연결: NotificationService.processNotifications
 */
@Component
@RequiredArgsConstructor
public class NotificationScheduler {

    private final NotificationService notificationService;

    /** 매분 0초에 보낼 알림을 처리한다 */
    @Scheduled(cron = "0 */1 * * * *")
    @SchedulerLock(name = "notification_send_job", lockAtLeastFor = "PT50S", lockAtMostFor = "PT2M")
    public void sendNotifications() {
        notificationService.processNotifications(LocalDateTime.now());
    }
}
