package com.ssafy.yaksok.facade.userProductNotification;

import com.ssafy.yaksok.notification.enums.NotificationEnums;
import com.ssafy.yaksok.notification.service.NotificationService;
import com.ssafy.yaksok.product.dto.RegisterUserProductRequest;
import com.ssafy.yaksok.product.dto.RegisterUserProductSelfRequest;
import com.ssafy.yaksok.product.entity.UserProduct;
import com.ssafy.yaksok.product.service.UserProductService;
import com.ssafy.yaksok.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * 기능: 내 영양제, 복용 알림
 * 하는 일: 영양제 등록과 알림 만들기를 한 번에 한다 (DB 제품, 이름만, 성분표와 함께).
 * 연결: ProductController, UserProductService, NotificationService
 */
@Service
@RequiredArgsConstructor
public class UserProductNotificationService {
    private final UserService userService;
    private final UserProductService userProductService;
    private final NotificationService notificationService;

    /** 이름만으로 영양제를 등록한다 (성분 없음) */
    public void registerUserProductSelf(Long userId, RegisterUserProductSelfRequest request) {
        UserProduct userProduct = UserProduct.create(userService.findByUserId((userId)), request.getNickname());
        userProductService.registerUserProductSelf(userProduct);
    }

    /** 이름으로 등록한 영양제에 알림을 만든다 */
    public void registerNotification(Long userId, RegisterUserProductSelfRequest request) {
        UserProduct userProduct = userProductService.findByUserIdAndNickname(userId, request.getNickname());
        notificationService.createNotification(userId, userProduct.getId(), request.getNickname(), request.getTime(),
                request.getCategory());
    }

    /** DB에 없는 제품: 성분과 함께 등록하고, 시간이 있으면 알림도 만든다 */
    @Transactional
    public Long registerCustomProduct(Long userId, com.ssafy.yaksok.product.dto.RegisterCustomProductRequest request) {
        UserProduct saved = userProductService.registerCustomProduct(userId, request);
        if (request.getTime() != null && request.getCategory() != null) {
            notificationService.createNotification(userId, saved.getId(), saved.getNickname(), request.getTime(),
                    request.getCategory());
        }
        return saved.getId();
    }

    /** DB 제품을 등록하고, 시간이 있으면 알림도 만든다 */
    @Transactional
    public void registerUserProductWithNotification(Long userId, RegisterUserProductRequest request) {
        // 1. 제품 등록
        UserProduct saved = userProductService.registerUserProduct(userId, request);

        // 2. 알림 등록 (시간과 카테고리 정보가 있는 경우에만)
        if (request.getIntakeTime() != null && request.getIntakeCategory() != null) {
            try {
                LocalTime intakeTime = LocalTime.parse(request.getIntakeTime(), DateTimeFormatter.ofPattern("HH:mm"));
                NotificationEnums.Category category = NotificationEnums.Category.valueOf(request.getIntakeCategory());

                notificationService.createNotification(userId, saved.getId(), saved.getNickname(), intakeTime,
                        category);
            } catch (Exception e) {
                // 파싱 에러나 카테고리 매칭 에러 시 알림 등록만 스킵 (제품은 이미 등록됨)
                // 로그만 남기고 조용히 처리하거나 기본값 설정을 고려할 수 있음
            }
        }
    }
}
