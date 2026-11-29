package com.ssafy.yaksok.notification.infrastructure.fcm.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import java.io.InputStream;

/**
 * 기능: 복용 알림(푸시, 운영에서 꺼 둠)
 * 하는 일: Firebase 서비스 계정 키가 있으면 푸시를 켠다. 비어 있거나 파일이 없으면 경고만 남긴다.
 */
@Slf4j
@Configuration
public class FirebaseConfig {

    @Value("${firebase.credentials.path}")
    private Resource credentialsResource;

    /** 서버가 뜰 때 Firebase를 준비한다 (키가 없으면 건너뜀) */
    @PostConstruct
    public void initialize() {
        // 값이 비어 있으면 Spring이 null을 넣는다. Firebase는 쓰지 않을 수 있으니 멈추지 말고 끈다
        if (credentialsResource == null || !credentialsResource.exists()) {
            log.warn("Firebase 서비스 계정 키 파일을 찾을 수 없습니다. FCM 푸시 알림이 비활성화됩니다.");
            return;
        }

        try (InputStream is = credentialsResource.getInputStream()) {
            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(is))
                    .build();

            if (FirebaseApp.getApps().isEmpty()) {
                FirebaseApp.initializeApp(options);
            }
        } catch (Exception e) {
            log.warn("Firebase 초기화 실패. FCM 푸시 알림이 비활성화됩니다. 원인: {}", e.getMessage());
        }
    }
}