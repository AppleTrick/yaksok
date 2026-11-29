package com.ssafy.yaksok.product.dto;

import com.ssafy.yaksok.notification.enums.NotificationEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalTime;

/**
 * 기능: 내 영양제
 * 하는 일: 이름만으로 등록하는 요청 (이름, 식전후, 시각).
 */
@Getter
@AllArgsConstructor
public class RegisterUserProductSelfRequest {
    private String nickname;
    private NotificationEnums.Category category;
    private LocalTime time;
}
