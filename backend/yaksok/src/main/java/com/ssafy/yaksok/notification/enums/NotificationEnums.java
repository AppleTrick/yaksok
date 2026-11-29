package com.ssafy.yaksok.notification.enums;

/**
 * 기능: 복용 알림
 * 하는 일: 식전·식후·자기 전, 푸시 플랫폼(웹·안드로이드·iOS) 값 목록.
 */
public final class NotificationEnums {

    private NotificationEnums() {
    }

    public enum Category {
        BEFOREMEAL, AFTERMEAL, BEFORESLEEP
    }

    public enum Platform {
        WEB, ANDROID, IOS;
    }
}
