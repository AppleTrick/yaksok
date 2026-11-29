package com.ssafy.yaksok.ingredient.service;

import com.ssafy.yaksok.ingredient.entity.IntakeUpperLimit;
import com.ssafy.yaksok.ingredient.repository.IntakeUpperLimitRepository;
import com.ssafy.yaksok.user.entity.User;
import com.ssafy.yaksok.user.enums.UserEnums;
import com.ssafy.yaksok.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 기능: 과다 섭취 판단
 * 하는 일: 사용자 성별·나이대에 맞는 상한섭취량을 고른다. 여러 구간에 걸치면 낮은 값, 모르면 성인 최저값.
 * 연결: OcrAnalysisService, OverdoseCheckService
 *
 * 사용자에게 맞는 상한섭취량(2025 KDRIs)을 고른다.
 *
 * <p>사용자 정보는 10년 단위(20대, 60대 ...)라 섭취기준의 나이 구간(19~29, 30~49, 50~64, 65~74, 75~)과
 * 딱 맞지 않는다. 걸치는 구간이 여럿이면 <b>가장 낮은 값</b>을 쓴다 (위험을 늦게 알리지 않게).
 * 성별·나이를 모르면 성인(19세 이상) 전체에서 가장 낮은 값을 쓴다.
 */
@Service
@RequiredArgsConstructor
public class UpperLimitService {

    private final IntakeUpperLimitRepository repository;
    private final UserRepository userRepository;

    /** 성분 ID → 상한섭취량 (성분 기준 단위). 상한이 없는 성분은 들어 있지 않다 */
    @Transactional(readOnly = true)
    public Map<Long, BigDecimal> forUser(Long userId) {
        User user = userId == null ? null : userRepository.findById(userId).orElse(null);
        return pick(repository.findAllWithIngredient(),
                user == null ? null : user.getGender(), user == null ? null : user.getAgeGroup());
    }

    /** 성별·나이에 맞는 줄만 골라 성분마다 가장 낮은 값을 남긴다 */
    static Map<Long, BigDecimal> pick(List<IntakeUpperLimit> rows, UserEnums.Gender gender, UserEnums.AgeGroup age) {
        int[] range = ageRange(age);
        Map<Long, BigDecimal> out = new HashMap<>();
        for (IntakeUpperLimit r : rows) {
            boolean sexOk = r.getSex() == IntakeUpperLimit.Sex.ALL || gender == null || r.getSex().name().equals(gender.name());
            boolean ageOk = r.getAgeFrom() <= range[1] && r.getAgeTo() >= range[0];
            if (!sexOk || !ageOk) continue;
            out.merge(r.getIngredient().getId(), r.getAmount(), (a, b) -> a.min(b));
        }
        return out;
    }

    /** 10년 단위 나이 → [시작, 끝]. 모르면 성인 전체 */
    static int[] ageRange(UserEnums.AgeGroup age) {
        if (age == null) return new int[]{19, 200};
        return switch (age) {
            case TEN -> new int[]{15, 19};
            case TWENTY -> new int[]{20, 29};
            case THIRTY -> new int[]{30, 39};
            case FORTY -> new int[]{40, 49};
            case FIFTY -> new int[]{50, 59};
            case SIXTY -> new int[]{60, 69};
            case SEVENTY -> new int[]{70, 79};
            case EIGHTY, NINETY -> new int[]{80, 200};
        };
    }
}
