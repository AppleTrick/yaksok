package com.ssafy.yaksok.product.dto;

import com.ssafy.yaksok.notification.enums.NotificationEnums;
import com.ssafy.yaksok.product.entity.UserProductIngredient;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

/**
 * 기능: 개인 등록(성분표)
 * 하는 일: 성분표로 확인한 성분과 함께 등록하는 요청. 성분 60개까지, 함량은 0보다 커야 한다.
 * 연결: UserProductService.registerCustomProduct
 *
 * DB에 없는 제품을 성분과 함께 등록한다. 성분 값은 사용자가 화면에서 확인한 것이다.
 */
@Getter
@NoArgsConstructor
public class RegisterCustomProductRequest {

    @NotBlank
    @Size(max = 100)
    private String nickname;

    /** 사진 분석에서 나온 이름 후보 (있으면, 기록용) */
    @Size(max = 255)
    private String scannedName;

    @Min(1)
    @Max(10)
    private Integer dailyDose = 1;

    private NotificationEnums.Category category;

    private LocalTime time;

    @Valid
    @Size(max = 60)
    private List<Item> ingredients = List.of();

    @Getter
    @NoArgsConstructor
    public static class Item {
        @NotNull
        private Long ingredientId;

        @NotNull
        @DecimalMin(value = "0", inclusive = false)
        private BigDecimal amount;

        private UserProductIngredient.Source source = UserProductIngredient.Source.LABEL;
    }
}
