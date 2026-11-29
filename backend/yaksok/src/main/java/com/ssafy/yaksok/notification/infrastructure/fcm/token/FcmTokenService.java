package com.ssafy.yaksok.notification.infrastructure.fcm.token;

import com.ssafy.yaksok.global.exception.BusinessException;
import com.ssafy.yaksok.global.exception.ErrorCode;
import com.ssafy.yaksok.notification.enums.NotificationEnums;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * 기능: 복용 알림(푸시, 운영에서 꺼 둠)
 * 하는 일: 푸시 토큰을 저장·확인·끄기.
 * 주의: updateTokenActive, existedByUserId는 쓰는 곳이 없다
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FcmTokenService {

    private final FcmTokenRepository fcmTokenRepository;

    /** 켜진 토큰이 없으면 오류 */
    public void verifyFcmToken(long userId) {
        if (!fcmTokenRepository.existsByUserIdAndActiveTrue(userId)) {
            throw new BusinessException(ErrorCode.FCM_TOKEN_NOT_FOUND);
        }
    }

    // CRUD
    @org.springframework.transaction.annotation.Transactional
    public void createOrUpdateFcmToken(long userId, FcmTokenRequest request) {
        log.info("FCM 토큰 동기화 요청 처리 시작: userId={}, platform={}", userId, request.getDeviceType());
        fcmTokenRepository.findByUserIdAndPlatform(userId, request.getDeviceType())
                .ifPresentOrElse(
                        existing -> {
                            log.info("기존 FCM 토큰 업데이트: userId={}, platform={}", userId, request.getDeviceType());
                            existing.updateToken(request.getFcmToken());
                        },
                        () -> {
                            log.info("새로운 FCM 토큰 저장: userId={}, platform={}", userId, request.getDeviceType());
                            fcmTokenRepository.save(
                                    UserFcmToken.createToken(
                                            userId,
                                            request.getFcmToken(),
                                            request.getDeviceType()));
                        });
        log.info("FCM 토큰 동기화 요청 처리 완료: userId={}", userId);
    }

    /** 사용자·기기 종류로 토큰 찾기 */
    public Optional<UserFcmToken> findByUserIdAndPlatform(long userId, NotificationEnums.Platform platform) {
        return fcmTokenRepository.findByUserIdAndPlatform(userId, platform);
    }

    /** 사용자의 켜진 토큰 전부 */
    public List<UserFcmToken> findAllByUserIdAndActiveTrue(long userId) {
        return fcmTokenRepository.findAllByUserIdAndActiveTrue(userId);
    }

    /** 사용자 토큰 하나 (없으면 오류) */
    public UserFcmToken findByUserId(long userId) {
        return fcmTokenRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.FCM_TOKEN_NOT_FOUND));
    }

    /** 토큰 값을 바꾼다 */
    public void updateToken(long userId, String token) {
        UserFcmToken userFcmToken = findByUserId(userId);

        userFcmToken.updateToken(token);
    }

    /** 토큰 켜기·끄기 (쓰는 곳 없음) */
    public void updateTokenActive(long userId, boolean active) {
        UserFcmToken userFcmToken = findByUserId(userId);

        userFcmToken.changeActive(active);
    }

    /** 발송에 실패한 토큰을 끈다 */
    @org.springframework.transaction.annotation.Transactional
    public void deactivateToken(String token) {
        fcmTokenRepository.findByToken(token)
                .ifPresent(t -> {
                    log.info("유효하지 않은 FCM 토큰 비활성화 처리: userId={}", t.getUserId());
                    t.changeActive(false);
                });
    }

    /** 토큰이 있는지 (쓰는 곳 없음) */
    public boolean existedByUserId(long userId) {
        return fcmTokenRepository.existsByUserId(userId);
    }

}
