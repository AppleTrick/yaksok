package com.ssafy.yaksok.analyze.service;

import com.ssafy.yaksok.analyze.dto.IngredientOverdoseResult;
import com.ssafy.yaksok.analyze.dto.IngredientSummary;
import com.ssafy.yaksok.analyze.dto.OverdoseCheckResponse;
import com.ssafy.yaksok.analyze.dto.SimulationProductRequest;
import com.ssafy.yaksok.analyze.repository.OverdoseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 과복용 체크 서비스 구현체
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OverdoseCheckService {

    private final OverdoseRepository overdoseRepository;
    private final com.ssafy.yaksok.ingredient.service.UpperLimitService upperLimitService;

    public OverdoseCheckResponse checkOverdose(Long userId) {
        List<IngredientSummary> summaries = overdoseRepository.findAllIngredientSummaryByUserId(userId);
        return buildOverdoseResponse(userId, summaries);
    }

    public OverdoseCheckResponse checkOverdoseWithaddProduct(Long userId,
            List<SimulationProductRequest> additionalProducts) {
        List<IngredientSummary> dbSummaries = overdoseRepository.findAllIngredientSummaryByUserId(userId);

        Map<Long, IngredientSummary> mergedMap = new HashMap<>();
        for (IngredientSummary s : dbSummaries) {
            mergedMap.put(s.getIngredientId(), s);
        }

        for (SimulationProductRequest product : additionalProducts) {
            List<IngredientSummary> productSummaries = overdoseRepository.findIngredientsByProductId(
                    product.getProductId(),
                    product.getDailyDose());

            for (IngredientSummary ps : productSummaries) {
                if (mergedMap.containsKey(ps.getIngredientId())) {
                    IngredientSummary existing = mergedMap.get(ps.getIngredientId());
                    Double newTotal = existing.getTotalAmount() + ps.getTotalAmount();
                    existing.setTotalAmount(newTotal);
                } else {
                    mergedMap.put(ps.getIngredientId(), ps);
                }
            }
        }

        return buildOverdoseResponse(userId, new ArrayList<>(mergedMap.values()));
    }

    private OverdoseCheckResponse buildOverdoseResponse(Long userId, List<IngredientSummary> summaries) {
        List<IngredientOverdoseResult> results = new ArrayList<>();
        int overdoseCount = 0;
        int dangerCount = 0;
        java.util.Map<Long, java.math.BigDecimal> upperLimits = upperLimitService.forUser(userId);

        for (IngredientSummary summary : summaries) {
            boolean isOverdose = false;

            if (summary.getMaxIntakeValue() != null && summary.getTotalAmount() != null) {
                isOverdose = summary.getTotalAmount() > summary.getMaxIntakeValue();
            }

            // 상한섭취량(2025 한국인 영양소 섭취기준)을 넘으면 위험. 식약처 범위를 넘는 것(isOverdose)보다 무겁다
            java.math.BigDecimal ul = upperLimits.get(summary.getIngredientId());
            boolean isDanger = ul != null && summary.getTotalAmount() != null
                    && java.math.BigDecimal.valueOf(summary.getTotalAmount()).compareTo(ul) > 0;

            if (isOverdose) {
                overdoseCount++;
            }
            if (isDanger) {
                dangerCount++;
            }

            IngredientOverdoseResult result = IngredientOverdoseResult.builder()
                    .ingredientId(summary.getIngredientId())
                    .ingredientName(summary.getIngredientName())
                    .totalAmount(summary.getTotalAmount())
                    .maxIntakeValue(summary.getMaxIntakeValue())
                    .minIntakeValue(summary.getMinIntakeValue())
                    .unit(summary.getUnit())
                    .isOverdose(isOverdose)
                    .upperLimit(ul == null ? null : ul.doubleValue())
                    .isDanger(isDanger)
                    .build();

            results.add(result);
        }

        return OverdoseCheckResponse.builder()
                .userId(userId)
                .hasAnyOverdose(overdoseCount > 0)
                .overdoseCount(overdoseCount)
                .dangerCount(dangerCount)
                .totalIngredientCount(results.size())
                .results(results)
                .build();
    }
}
