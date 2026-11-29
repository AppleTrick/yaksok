package com.ssafy.yaksok.product.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 기능: 개인 등록(성분표)
 * 하는 일: DB에 없어 직접 등록한 제품 이름 기록(unknown_product_report). 사용자 정보는 남기지 않는다.
 *
 * DB에 없어 사용자가 직접 등록한 제품 기록. 많이 들어온 이름부터 공용 제품 DB를 보강하는 데 쓴다.
 * 사용자 정보는 남기지 않는다 (이름과 라벨에서 읽은 성분 수만).
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "unknown_product_report", indexes = @Index(name = "idx_upr_name", columnList = "name"))
public class UnknownProductReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    /** 사진 분석에서 나온 이름 후보 (있으면). DB 이름과 비교해 맞추기 실패 원인을 본다 */
    @Column(name = "scanned_name")
    private String scannedName;

    @Column(name = "ingredient_count", nullable = false)
    private int ingredientCount;

    @Column(name = "from_label", nullable = false)
    private boolean fromLabel;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public static UnknownProductReport of(String name, String scannedName, int ingredientCount, boolean fromLabel) {
        UnknownProductReport r = new UnknownProductReport();
        r.name = name;
        r.scannedName = scannedName;
        r.ingredientCount = ingredientCount;
        r.fromLabel = fromLabel;
        r.createdAt = LocalDateTime.now();
        return r;
    }
}
