package com.ssafy.yaksok.product.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 기능: 내 영양제, DB에 없는 제품 찾기
 * 하는 일: 제품 표(product). 식약처 데이터 39,794개 + 식약처 실시간 조회·인터넷 검색으로 찾은 제품(출처 칸으로 구분).
 * 연결: ProductIngredient, UserProduct, ProductLookupService
 * 주의: 이름에 고유 조건이 없다. 처음 넣은 제품은 품목제조번호가 없다
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "product")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "PRDLST_NM")
    private String prdlstNm;

    @Column(name = "PRIMARY_FNCLTY", columnDefinition = "TEXT")
    private String primaryFnclty;

    @Column(name = "NTK_MTHD", columnDefinition = "TEXT")
    private String ntkMthd;

    @Column(name = "IFTKN_ATNT_MATR_CN", columnDefinition = "TEXT")
    private String iftknAtntMatrCn;

    /** 품목제조번호 (식약처). 처음 적재분(CSV)에는 없다 */
    @Column(name = "report_no", length = 30)
    private String reportNo;

    /** 제조사 */
    @Column(name = "manufacturer")
    private String manufacturer;

    /** 정보 출처: null 또는 MFDS_CSV(처음 적재), MFDS_API(식약처 실시간 조회), WEB(인터넷 검색) */
    @Column(name = "source", length = 20)
    private String source;

    /** 인터넷 검색 정보의 출처 페이지 */
    @Column(name = "source_url", length = 1000)
    private String sourceUrl;

    @Column(name = "fetched_at")
    private java.time.LocalDateTime fetchedAt;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL)
    private List<ProductIngredient> productIngredients = new ArrayList<>();

    /** 제품을 만든다 (이름, 기능성, 섭취 방법, 주의 사항) */
    @Builder
    public Product(String prdlstNm, String primaryFnclty, String ntkMthd, String iftknAtntMatrCn) {
        this.prdlstNm = prdlstNm;
        this.primaryFnclty = primaryFnclty;
        this.ntkMthd = ntkMthd;
        this.iftknAtntMatrCn = iftknAtntMatrCn;
    }

    /** 식약처 실시간 조회나 인터넷 검색으로 찾은 제품 */
    public static Product found(String name, String fnclty, String ntkMthd, String caution,
                                String reportNo, String manufacturer, String source, String sourceUrl) {
        Product p = new Product(name, fnclty, ntkMthd, caution);
        p.reportNo = reportNo;
        p.manufacturer = manufacturer;
        p.source = source;
        p.sourceUrl = sourceUrl;
        p.fetchedAt = java.time.LocalDateTime.now();
        return p;
    }

    /** 인터넷 검색 정보를 나중에 식약처 공식 정보로 바꿀 때 */
    public boolean isFromWeb() {
        return "WEB".equals(source);
    }

    /** 제품명 */
    public String getName() {
        return this.prdlstNm;
    }

    // 편의 메소드: 섭취 방법
    public String getIntakeMethod() {
        return this.ntkMthd;
    }

    // 편의 메소드: 주의사항
    public String getPrecautions() {
        return this.iftknAtntMatrCn;
    }

    // 편의 메소드: 주요 기능
    public String getPrimaryFunction() {
        return this.primaryFnclty;
    }
}