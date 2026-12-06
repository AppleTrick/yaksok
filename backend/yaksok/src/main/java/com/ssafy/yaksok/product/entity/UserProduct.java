package com.ssafy.yaksok.product.entity;

import com.ssafy.yaksok.user.entity.User;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 기능: 내 영양제
 * 하는 일: 내 영양제 표(user_product). DB 제품을 가리키거나(product_id), 직접 등록이면 비어 있다.
 * 연결: Notification, UserProductIngredient, IntakeRecord(표만 있음), SupplementIcon
 * 주의: active를 '복용 중'과 '오늘 먹음' 두 뜻으로 쓴다 (FEATURES.md 문제 목록)
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "user_product")
public class UserProduct {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "product_id", nullable = true)
    private Product product;

    private String nickname;

    private Integer dailyDose;

    @Column(precision = 10, scale = 2)
    private BigDecimal doseAmount;

    private String doseUnit;

    @Column(nullable = false)
    private boolean active;

    @Column(updatable = false)
    private LocalDateTime createdAt;

    /** 사용자가 고른 아이콘 모양. 고르지 않았으면 null (화면이 이름으로 짐작) */
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private SupplementIcon icon;

    /** DB 제품으로 내 영양제를 만든다 */
    public static UserProduct create(
            User user,
            Product product,
            String nickname,
            Integer dailyDose,
            BigDecimal doseAmount,
            String doseUnit) {
        UserProduct up = new UserProduct();
        up.user = user;
        up.product = product;
        up.nickname = nickname;
        up.dailyDose = dailyDose;
        up.doseAmount = doseAmount;
        up.doseUnit = doseUnit;
        up.active = true;
        up.createdAt = LocalDateTime.now();
        return up;
    }

    /** 이름만으로 내 영양제를 만든다 */
    public static UserProduct create(User user, String nickname) {
        UserProduct up = new UserProduct();
        up.user = user;
        up.product = null;
        up.nickname = nickname;
        up.dailyDose = null;
        up.doseAmount = null;
        up.doseUnit = null;
        up.active = true;
        up.createdAt = LocalDateTime.now();
        return up;
    }

    /** 아이콘 모양을 바꾼다 */
    public void changeIcon(SupplementIcon icon) {
        this.icon = icon;
    }

    /**
     * 복용 체크 - active를 true로 변경
     */
    public void activate() {
        this.active = true;
    }

    /**
     * 복용 해제 - active를 false로 변경 (필요시 사용)
     */
    public void deactivate() {
        this.active = false;
    }
}
