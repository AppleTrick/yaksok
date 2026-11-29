package com.ssafy.yaksok.analyze.controller;

import com.ssafy.yaksok.global.dto.ApiResponse;
import com.ssafy.yaksok.global.util.ResponseUtil;
import com.ssafy.yaksok.global.ratelimit.RateLimiter;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.ssafy.yaksok.analyze.service.AnalyzeService;
import com.ssafy.yaksok.analyze.dto.SupplementAnalysisResponse;
import com.ssafy.yaksok.analyze.dto.LabelParseResponse;
import com.ssafy.yaksok.analyze.label.LabelService;
import com.ssafy.yaksok.security.principal.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

/**
 * 기능: 사진 분석, 개인 등록(성분표)
 * 하는 일: 사진 분석과 성분표 읽기 API. 사용자별 요청 제한(토큰 버킷)을 먼저 건다.
 * 연결: AnalyzeService, LabelService, RateLimiter. 화면 features/scan, features/label
 * 주의: GET /test는 아무 일도 하지 않는 시험용 주소다 (FEATURES.md 문제 목록)
 *
 * 영양제 분석 컨트롤러
 * 
 * 카메라로 촬영된 영양제 이미지를 분석하고
 * 화면 표시용 박스 데이터와 상세 리포트 데이터를 통합하여 제공합니다.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/analyze")
@RequiredArgsConstructor
public class AnalyzeController {

    private final AnalyzeService analyzeService;
    private final RateLimiter rateLimiter;
    private final LabelService labelService;

    /**
     * DB에 없는 제품의 성분표(영양·기능정보) 사진을 읽어 성분·함량 후보를 돌려준다. 저장하지 않는다.
     * POST /api/v1/analyze/label
     */
    @PostMapping("/label")
    public ResponseEntity<ApiResponse<LabelParseResponse>> readLabel(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserPrincipal principal) {
        // 사진 분석과 같은 버킷을 쓴다: AI 서버를 쓰는 요청은 사용자당 합쳐서 센다
        rateLimiter.check("analyze", principal.getUserId(), 5, Duration.ofSeconds(10));
        try {
            return ResponseUtil.ok(labelService.read(file.getBytes()));
        } catch (java.io.IOException e) {
            throw new com.ssafy.yaksok.global.exception.BusinessException(
                    com.ssafy.yaksok.global.exception.ErrorCode.ANALYZE_INVALID_IMAGE);
        }
    }

    /**
     * 영양제 이미지 분석 및 통합 리포트 생성
     * POST /api/v1/analyze
     * 
     * @param file 영양제 이미지 파일
     * @return 분석 결과 (DisplayData + ReportData)
     */
    @PostMapping
    public ResponseEntity<ApiResponse<SupplementAnalysisResponse>> analyzeSupplement(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long userId = principal.getUserId();
        rateLimiter.check("analyze", userId, 5, Duration.ofSeconds(10));
        log.info("영양제 분석 API 호출 시작: User ID={}, File={}", userId, file.getOriginalFilename());
        long startTime = System.currentTimeMillis();

        SupplementAnalysisResponse response = analyzeService.analyzeSupplement(file, userId);

        long duration = System.currentTimeMillis() - startTime;
        log.info("영양제 분석 API 호출 완료: User ID={}, 소요 시간={}ms", userId, duration);

        return ResponseUtil.ok(response);
    }

    /** 아무 일도 하지 않고 성공만 돌려주는 시험용 주소 */
    @GetMapping("/test")
    public ResponseEntity<ApiResponse<Void>> analyzeTest(){
        return ResponseUtil.ok();
    }
}