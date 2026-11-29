package com.ssafy.yaksok.analyze.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 기능: 사진 분석, DB에 없는 제품 찾기
 * 하는 일: 분석 결과 응답. 찾은 상자마다 후보 제품과 성분(내 섭취량과 합친 주의·위험 상태)을 담는다.
 * 연결: ScanResultService, ProductLookupService가 만들고 화면 features/scan·report가 읽는다
 *
 * 영양제 분석 결과 응답 DTO
 * FastAPI 분석 결과를 DB/LLM으로 정제 후 프론트엔드에 반환
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SupplementAnalysisResponse {

    private ReportData reportData;
    private java.util.Map<String, Integer> timings; // 단계별 시간(ms): detect, ocr, match

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReportData {
        private List<ReportProductInfo> products;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReportProductInfo {
        private Long productId;
        private String name;
        private List<Double> box;
        private Double confidence;
        private List<CandidateInfo> candidates;
        private List<FastApiAnalysisResult.TextLine> texts;
        private List<ProductIngredientInfo> ingredients;
        private String intakeTime; // HH:mm:ss 형식 (예: "08:00:00")
        private String intakeCategory; // AFTERMEAL, BEFOREMEAL, BEFORESLEEP
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CandidateInfo {
        private Long productId;
        private String name;
        private double score;
        private String intakeMethod; // 성분량의 기준이 되는 섭취 방법 (식약처, 예: "1일 1회, 1회 1포")
        private String source; // null/MFDS_CSV/MFDS_API = 식약처, WEB = 인터넷 검색 정보
        private String sourceUrl; // 인터넷 정보의 출처 페이지
        private String manufacturer;
        private List<ProductIngredientInfo> ingredients;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProductIngredientInfo {
        private String name;
        private String amount;
        private String unit;
        private String myAmount; // 유저 현재까지 섭취량
        private String totalAmount; // myAmount + amount
        private String status; // "safe" | "warning"(식약처 범위 넘음) | "danger"(상한섭취량 넘음) | "unknown"
        private String maxAmount; // 식약처 고시 일일섭취량 상한 (모르면 null). 화면이 막대에 선을 긋는다
        private String upperLimit; // 상한섭취량, 2025 한국인 영양소 섭취기준 (없으면 null)
    }
}