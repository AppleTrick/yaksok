package com.ssafy.yaksok.notification.repository;

import com.ssafy.yaksok.notification.entity.NotificationSetting;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 기능: 복용 알림
 * 하는 일: 방해금지 설정 조회.
 */
public interface NotificationSettingRepository extends JpaRepository<NotificationSetting, Long> {
    Optional<NotificationSetting> findByUserId(Long userId);
}
