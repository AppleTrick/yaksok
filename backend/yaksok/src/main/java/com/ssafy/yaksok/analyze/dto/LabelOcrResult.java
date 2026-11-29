package com.ssafy.yaksok.analyze.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 기능: 개인 등록(성분표)
 * 하는 일: AI 서버 /ai/v1/ocr 응답. 성분표 사진을 위에서 아래로 읽은 줄.
 * 연결: AiServerClient.readLabel
 *
 * AI 서버 /ai/v1/ocr 응답: 성분표 사진을 위에서 아래로 읽은 줄
 */
@Getter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class LabelOcrResult {
    private List<Line> lines = List.of();

    @Getter
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Line {
        private String text;
        private double score;
    }
}
