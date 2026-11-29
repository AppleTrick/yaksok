package com.ssafy.yaksok.product.entity;

import com.ssafy.yaksok.ingredient.entity.Ingredient;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 기능: 개인 등록(성분표)
 * 하는 일: DB에 없는 제품의 성분(user_product_ingredient). 그 사용자 제품에만 붙는다.
 *
 * DB(식약처 데이터)에 없는 제품의 성분. 사용자 한 사람의 제품에만 붙고 공용 product_ingredient 에는 넣지 않는다.
 * 값은 성분표 사진에서 읽은 뒤 사용자가 확인한 것(LABEL) 또는 직접 넣은 것(MANUAL)이다.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "user_product_ingredient", indexes = @Index(name = "idx_upi_user_product", columnList = "user_product_id"))
public class UserProductIngredient {

    public enum Source { LABEL, MANUAL }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_product_id", nullable = false)
    private UserProduct userProduct;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ingredient_id", nullable = false)
    private Ingredient ingredient;

    @Column(name = "ingredient_amount", precision = 20, scale = 6, nullable = false)
    private BigDecimal amount;

    @Column(name = "amount_unit", nullable = false)
    private String unit;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Source source;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** 성분 한 줄을 만든다 (단위는 성분 기준 단위) */
    public static UserProductIngredient of(UserProduct up, Ingredient ingredient, BigDecimal amount, Source source) {
        UserProductIngredient x = new UserProductIngredient();
        x.userProduct = up;
        x.ingredient = ingredient;
        x.amount = amount;
        x.unit = ingredient.getDisplayUnit();   // 성분표 해석 때 성분의 기준 단위로 바꿔 둔다
        x.source = source;
        x.createdAt = LocalDateTime.now();
        return x;
    }
}
