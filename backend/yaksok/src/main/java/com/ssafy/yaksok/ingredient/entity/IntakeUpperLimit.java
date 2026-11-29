package com.ssafy.yaksok.ingredient.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 기능: 과다 섭취 판단
 * 하는 일: 상한섭취량(intake_upper_limit). 성별·나이 구간마다 값이 다르다 (위험 기준).
 * 연결: UpperLimitService. 데이터는 운영 DB에 직접 넣는다
 *
 * 상한섭취량 (한국인 영양소 섭취기준 2025, 보건복지부). 넘으면 "위험".
 * 성별·나이 구간마다 값이 다르다 (예: 칼슘 30~49세 남자 2,500mg, 여자 2,000mg).
 * 값은 성분 사전의 기준 단위(display_unit)로 넣는다. 데이터는 운영 DB에서 직접 넣는다 (git에 넣지 않음).
 * 성분 사전의 min/max(식약처 고시 일일섭취량 범위)와는 다른 기준이다. 그쪽은 "주의".
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "intake_upper_limit", indexes = @Index(name = "idx_iul_ingredient", columnList = "ingredient_id"))
public class IntakeUpperLimit {

    public enum Sex { MALE, FEMALE, ALL }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ingredient_id", nullable = false)
    private Ingredient ingredient;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Sex sex;

    /** 이 나이부터 (포함) */
    @Column(name = "age_from", nullable = false)
    private int ageFrom;

    /** 이 나이까지 (포함). 끝이 없으면 200 */
    @Column(name = "age_to", nullable = false)
    private int ageTo;

    @Column(nullable = false, precision = 20, scale = 6)
    private BigDecimal amount;

    @Column(nullable = false, length = 20)
    private String unit;

    /** 기준에 대한 설명 (예: "보충제·강화식품으로 먹은 양에만 적용") */
    @Column(length = 255)
    private String note;

    /** 출처 (예: "2025 KDRIs 요약표 p.xvi") */
    @Column(nullable = false, length = 100)
    private String source;

    /** 상한섭취량 한 줄을 만든다 (시험용) */
    public static IntakeUpperLimit of(Ingredient ingredient, Sex sex, int ageFrom, int ageTo, BigDecimal amount,
                                      String unit, String note, String source) {
        IntakeUpperLimit u = new IntakeUpperLimit();
        u.ingredient = ingredient;
        u.sex = sex;
        u.ageFrom = ageFrom;
        u.ageTo = ageTo;
        u.amount = amount;
        u.unit = unit;
        u.note = note;
        u.source = source;
        return u;
    }
}
