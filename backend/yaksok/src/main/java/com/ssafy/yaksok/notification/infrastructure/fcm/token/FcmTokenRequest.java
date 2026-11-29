package com.ssafy.yaksok.notification.infrastructure.fcm.token;

import com.ssafy.yaksok.notification.enums.NotificationEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * 기능: 복용 알림(푸시, 운영에서 꺼 둠)
 * 하는 일: 푸시 토큰 저장 요청 (토큰, 기기 종류).
 */
@Getter
@AllArgsConstructor
public class FcmTokenRequest {
    private NotificationEnums.Platform deviceType;
    private String fcmToken;
    //가능하면 enums으로 관리해서 저장하기.
    //private String platform
}
