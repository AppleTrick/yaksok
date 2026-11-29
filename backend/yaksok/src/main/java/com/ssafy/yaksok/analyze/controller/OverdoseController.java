package com.ssafy.yaksok.analyze.controller;

import com.ssafy.yaksok.analyze.dto.OverdoseCheckResponse;
import com.ssafy.yaksok.analyze.dto.SimulationProductRequest;
import com.ssafy.yaksok.analyze.service.OverdoseCheckService;
import com.ssafy.yaksok.global.dto.ApiResponse;
import com.ssafy.yaksok.global.util.ResponseUtil;
import com.ssafy.yaksok.security.principal.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 기능: 과다 섭취 판단
 * 하는 일: 내 영양제 전체의 성분별 하루 섭취량과 주의·위험 여부를 돌려준다. 새 제품을 더했을 때도 미리 계산한다.
 * 연결: OverdoseCheckService. 로그인한 사람 것만 본다 (PR #12)
 *
 * 과복용 체크 Controller
 */
@RestController
@RequestMapping("/api/v1/analyze/overdose")
@RequiredArgsConstructor
public class OverdoseController {

    private final OverdoseCheckService overdoseCheckService;

    /**
     * 사용자의 성분별 과복용 여부 확인
     *
     * @return 성분별 과복용 boolean 목록
     */
    @GetMapping("/check")
    public ResponseEntity<ApiResponse<OverdoseCheckResponse>> checkOverdose(@AuthenticationPrincipal UserPrincipal principal) {
        // 주소의 userId가 아니라 로그인한 사람 기준 (예전에는 아무 번호나 넣어 남의 정보를 볼 수 있었다)
        OverdoseCheckResponse response = overdoseCheckService.checkOverdose(principal.getUserId());
        return ResponseUtil.ok(response);
    }

    /**
     * 시뮬레이션 포함 과복용 체크
     * 기존 복용 제품 + 추가 예정 제품을 함께 계산
     *
     * @param additionalProducts 추가할 제품 목록
     * @return 성분별 과복용 boolean 목록
     */
    @PostMapping("/simulate")
    public ResponseEntity<ApiResponse<OverdoseCheckResponse>> checkOverdoseWithaddProduct(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody List<SimulationProductRequest> additionalProducts) {
        OverdoseCheckResponse response = overdoseCheckService.checkOverdoseWithaddProduct(principal.getUserId(), additionalProducts);
        return ResponseUtil.ok(response);
    }
}
