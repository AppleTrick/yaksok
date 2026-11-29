package com.ssafy.yaksok.ingredient.service;

import com.ssafy.yaksok.ingredient.entity.Ingredient;
import com.ssafy.yaksok.ingredient.entity.IntakeUpperLimit;
import com.ssafy.yaksok.ingredient.entity.IntakeUpperLimit.Sex;
import com.ssafy.yaksok.user.enums.UserEnums.AgeGroup;
import com.ssafy.yaksok.user.enums.UserEnums.Gender;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 기능: 과다 섭취 판단 — 시험
 * 하는 일: 성별·나이에 맞는 상한섭취량 고르기.
 */
class UpperLimitServiceTest {

    private final Ingredient calcium = Ingredient.builder().id(24L).ingredientName("칼슘").displayUnit("mg").build();
    private final Ingredient vitD = Ingredient.builder().id(3L).ingredientName("비타민 D").displayUnit("μg").build();

    // 2025 KDRIs 칼슘 상한 (일부): 남 19~29 3,000 / 30~ 2,500, 여 19~29 2,500 / 30~ 2,000
    private final List<IntakeUpperLimit> rows = List.of(
            row(calcium, Sex.MALE, 19, 29, "3000"), row(calcium, Sex.MALE, 30, 200, "2500"),
            row(calcium, Sex.FEMALE, 19, 29, "2500"), row(calcium, Sex.FEMALE, 30, 200, "2000"),
            row(vitD, Sex.ALL, 19, 200, "100"));

    @Test
    void 성별과_나이에_맞는_값을_고른다() {
        assertThat(UpperLimitService.pick(rows, Gender.MALE, AgeGroup.TWENTY).get(24L)).isEqualByComparingTo("3000");
        assertThat(UpperLimitService.pick(rows, Gender.FEMALE, AgeGroup.FORTY).get(24L)).isEqualByComparingTo("2000");
        assertThat(UpperLimitService.pick(rows, Gender.FEMALE, AgeGroup.FORTY).get(3L)).isEqualByComparingTo("100");
    }

    @Test
    void 모르면_성인_전체에서_가장_낮은_값() {
        assertThat(UpperLimitService.pick(rows, null, null).get(24L)).isEqualByComparingTo("2000");
    }

    @Test
    void 구간에_걸치면_낮은_값() {
        // 10대(15~19)는 15~18 구간과 19~29 구간에 걸친다. 여기서는 19~29만 있으므로 그 값
        assertThat(UpperLimitService.pick(rows, Gender.MALE, AgeGroup.TEN).get(24L)).isEqualByComparingTo("3000");
        // 상한이 없는 성분은 넣지 않는다
        assertThat(UpperLimitService.pick(rows, Gender.MALE, AgeGroup.TWENTY)).doesNotContainKey(99L);
    }

    private static IntakeUpperLimit row(Ingredient i, Sex sex, int from, int to, String amount) {
        return IntakeUpperLimit.of(i, sex, from, to, new BigDecimal(amount), i.getDisplayUnit(), null, "test");
    }
}
