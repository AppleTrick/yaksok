package com.ssafy.yaksok.notification.repository;

import com.ssafy.yaksok.notification.entity.NotificationLog;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 기능: 복용 알림
 * 하는 일: 알림 기록 조회와 지우기.
 */
public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {
    void deleteAllByUserProductId(Long userProductId);
}
