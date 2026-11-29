package com.ssafy.yaksok.product.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

/**
 * 기능: 내 영양제
 * 하는 일: 내 영양제 한 줄과 성분, 성분 출처(DB·LABEL).
 */
@Getter
@AllArgsConstructor
public class UserProductResponse {

    private Long userProductId;
    private Long productId;
    private String productName;
    private String nickname;
    private Integer dailyDose;
    private BigDecimal doseAmount;
    private String doseUnit;
    private Boolean active;

    private List<ProductIngredientResponse> ingredients = List.of();
    /** 성분 출처: DB(식약처 데이터), LABEL(사용자가 성분표로 확인), null(성분 없음) */
    private String ingredientSource;

    /** 쿼리 결과로 한 줄을 만든다 (성분은 나중에 채움) */
    public UserProductResponse(
            Long userProductId,
            Long productId,
            String productName,
            String nickname,
            Integer dailyDose,
            BigDecimal doseAmount,
            String doseUnit,
            Boolean active) {
        this.userProductId = userProductId;
        this.productId = productId;
        this.productName = productName;
        this.nickname = nickname;
        this.dailyDose = dailyDose;
        this.doseAmount = doseAmount;
        this.doseUnit = doseUnit;
        this.active = active;
    }

    /** 성분을 채운다 */
    public void setIngredients(List<ProductIngredientResponse> ingredients) {
        this.ingredients = ingredients;
    }

    /** 성분 출처를 정한다 (DB, LABEL) */
    public void setIngredientSource(String ingredientSource) {
        this.ingredientSource = ingredientSource;
    }
}
