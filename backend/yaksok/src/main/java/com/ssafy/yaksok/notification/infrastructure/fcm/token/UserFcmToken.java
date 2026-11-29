package com.ssafy.yaksok.notification.infrastructure.fcm.token;

import com.ssafy.yaksok.notification.enums.NotificationEnums;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 기능: 복용 알림(푸시, 운영에서 꺼 둠)
 * 하는 일: 푸시 토큰 표(user_fcm_token). 사용자·기기 종류마다 하나.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserFcmToken {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="user_id", nullable = false)
    private Long userId;

    @Column(name="token", nullable = false, length = 512)
    private String token;

    @Enumerated(EnumType.STRING)
    @Column(name="platform")
    private NotificationEnums.Platform platform;

    @Column(name="active", nullable = false)
    private boolean active;

    @Column(name="created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name="updated_at")
    private LocalDateTime updatedAt;

    /** 토큰 한 줄을 만든다 (내부용) */
    private UserFcmToken(long userId, String token, NotificationEnums.Platform platform){
        this.userId = userId;
        this.token = token;
        this.platform = platform;
        this.active = true;
        this.createdAt = LocalDateTime.now();
    }

    /** 새 토큰 */
    public static UserFcmToken createToken(
            long userId,
            String Token,
            NotificationEnums.Platform platform
    ){
        return new UserFcmToken(userId, Token, platform);
    }

    public void changeUpdateAt(LocalDateTime time){ this.updatedAt = time;}

    /** 새 토큰을 받았으면 이전 실패로 꺼졌던 것도 다시 켠다 */
    public void updateToken(String token) {
        this.token = token;
        this.active = true;
        this.updatedAt = LocalDateTime.now();
    }

    public void changeActive(boolean active) { this.active = active; }
}
