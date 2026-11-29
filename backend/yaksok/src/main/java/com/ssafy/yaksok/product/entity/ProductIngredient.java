package com.ssafy.yaksok.product.entity;

import com.ssafy.yaksok.ingredient.entity.Ingredient;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 기능: 내 영양제, 과다 섭취 판단
 * 하는 일: 제품별 성분과 하루 함량(product_ingredient).
 * 주의: 단위가 성분 기준 단위와 다른 줄(%, 무게로 적힌 균 수 등)은 계산에서 빠진다 (PR #22)
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "product_ingredient")
public class ProductIngredient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ingredient_id")
    private Ingredient ingredient;

    @Column(name = "ingredient_amount")
    private BigDecimal ingredientAmount;

    @Column(name = "amount_unit")
    private String amountUnit;

    /** 제품 성분 한 줄을 만든다 */
    @Builder
    public ProductIngredient(Product product, Ingredient ingredient, BigDecimal ingredientAmount, String amountUnit) {
        this.product = product;
        this.ingredient = ingredient;
        this.ingredientAmount = ingredientAmount;
        this.amountUnit = amountUnit;
    }
}