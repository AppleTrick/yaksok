package com.ssafy.yaksok.notification.infrastructure.fcm.token;

import com.ssafy.yaksok.notification.enums.NotificationEnums;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 기능: 복용 알림(푸시, 운영에서 꺼 둠)
 * 하는 일: 푸시 토큰 조회.
 */
@Repository
public interface FcmTokenRepository extends JpaRepository<UserFcmToken, Long> {
    Optional<UserFcmToken> findByUserId(long userId);

    boolean existsByUserId(long userId);

    boolean existsByUserIdAndActiveTrue(long userId);

    List<UserFcmToken> findAllByUserIdAndActiveTrue(Long userId);

    Optional<UserFcmToken> findByUserIdAndPlatform(long userId, NotificationEnums.Platform platform);

    Optional<UserFcmToken> findByToken(String token);
}
