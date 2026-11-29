package com.ssafy.yaksok.global.init;

import com.ssafy.yaksok.ingredient.repository.IngredientRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 기능: (안 쓰임) 옛 성분 적재 — 시험
 * 하는 일: 주석 처리된 옛 성분 적재를 시험하던 것.
 * 주의: 지금 실패한다
 */
@SpringBootTest
@ActiveProfiles("local") // Use the local profile to connect to MySQL
class IngredientLoadingTest {

    @Autowired
    private IngredientRepository ingredientRepository;

    @Test
    void ingredientsAreLoadedOnStartup() {
        long count = ingredientRepository.count();
        assertThat(count).isGreaterThan(0);
        System.out.println("VERIFICATION: Loaded " + count + " ingredients.");
    }
}
