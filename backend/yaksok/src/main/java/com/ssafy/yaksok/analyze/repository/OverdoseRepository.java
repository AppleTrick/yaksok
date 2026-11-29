package com.ssafy.yaksok.analyze.repository;

import com.ssafy.yaksok.analyze.dto.IngredientSummary;
import com.ssafy.yaksok.product.entity.UserProduct;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 기능: 과다 섭취 판단
 * 하는 일: 내 영양제의 성분별 하루 섭취량을 DB에서 더한다. 공용 제품 성분과 개인 등록 성분을 합친다.
 * 연결: OverdoseCheckService, OcrAnalysisService
 * 주의: 단위가 성분 기준 단위와 다른 줄은 더하지 않는다 (PR #22)
 *
 * 과복용 체크를 위한 Repository
 */
@Repository
public interface OverdoseRepository extends JpaRepository<UserProduct, Long> {

    /**
     * 사용자의 성분별 일일 섭취량 합산 조회.
     * 단위가 성분 기준 단위와 다른 행(%, 질량으로 적힌 균 수 등 바꿀 수 없는 것)은 더하지 않는다
     */
    @Query("""
                SELECT new com.ssafy.yaksok.analyze.dto.IngredientSummary(
                    i.id,
                    i.ingredientName,
                    CAST(SUM(pi.ingredientAmount * up.dailyDose * COALESCE(up.doseAmount, 1.0)) AS double),
                    pi.amountUnit,
                    CAST(i.maxIntakeValue AS double),
                    CAST(i.minIntakeValue AS double)
                )
                FROM UserProduct up
                JOIN ProductIngredient pi ON up.product.id = pi.product.id
                JOIN Ingredient i ON pi.ingredient.id = i.id
                WHERE up.user.id = :userId AND up.active = true
                  AND pi.amountUnit = i.displayUnit
                GROUP BY i.id, i.ingredientName, pi.amountUnit, i.maxIntakeValue, i.minIntakeValue
            """)
    List<IngredientSummary> findIngredientSummaryByUserId(@Param("userId") Long userId);

    /**
     * 특정 제품의 성분 목록 조회 (시뮬레이션용)
     */
    @Query("""
                SELECT new com.ssafy.yaksok.analyze.dto.IngredientSummary(
                    i.id,
                    i.ingredientName,
                    CAST(pi.ingredientAmount * :dailyDose AS double),
                    pi.amountUnit,
                    CAST(i.maxIntakeValue AS double),
                    CAST(i.minIntakeValue AS double)
                )
                FROM ProductIngredient pi
                JOIN Ingredient i ON pi.ingredient.id = i.id
                WHERE pi.product.id = :productId
                  AND pi.amountUnit = i.displayUnit
            """)
    /** 제품 하나의 성분을 하루 횟수만큼 곱해 돌려준다 (미리 계산용) */
    List<IngredientSummary> findIngredientsByProductId(
            @Param("productId") Long productId,
            @Param("dailyDose") Integer dailyDose);

    /**
     * DB에 없어 직접 등록한 제품(사용자가 성분표로 확인한 성분)의 성분별 일일 섭취량.
     * 성분표는 "1일 섭취량당"으로 적혀 있으므로 그대로 하루 양이다. 하루 몇 번(dailyDose)은 알림에만 쓰고 곱하지 않는다
     */
    @Query("""
                SELECT new com.ssafy.yaksok.analyze.dto.IngredientSummary(
                    i.id,
                    i.ingredientName,
                    CAST(SUM(upi.amount) AS double),
                    upi.unit,
                    CAST(i.maxIntakeValue AS double),
                    CAST(i.minIntakeValue AS double)
                )
                FROM UserProductIngredient upi
                JOIN upi.userProduct up
                JOIN upi.ingredient i
                WHERE up.user.id = :userId AND up.active = true
                GROUP BY i.id, i.ingredientName, upi.unit, i.maxIntakeValue, i.minIntakeValue
            """)
    List<IngredientSummary> findCustomIngredientSummaryByUserId(@Param("userId") Long userId);

    /**
     * 내 영양제 전체(DB 제품 + 직접 등록 제품)의 성분별 일일 섭취량. 같은 성분·단위는 더한다
     */
    default List<IngredientSummary> findAllIngredientSummaryByUserId(Long userId) {
        java.util.Map<String, IngredientSummary> merged = new java.util.LinkedHashMap<>();
        java.util.stream.Stream.concat(findIngredientSummaryByUserId(userId).stream(),
                        findCustomIngredientSummaryByUserId(userId).stream())
                .forEach(s -> merged.merge(s.getIngredientId() + "|" + s.getUnit(), s, (a, b) -> {
                    a.setTotalAmount(a.getTotalAmount() + b.getTotalAmount());
                    return a;
                }));
        return new java.util.ArrayList<>(merged.values());
    }
}
