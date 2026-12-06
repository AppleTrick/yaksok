package com.ssafy.yaksok.product.controller;

import com.ssafy.yaksok.facade.userProductNotification.UserProductNotificationService;
import com.ssafy.yaksok.global.dto.ApiResponse;
import com.ssafy.yaksok.global.util.ResponseUtil;
import com.ssafy.yaksok.product.dto.*;
import com.ssafy.yaksok.product.service.ProductService;
import com.ssafy.yaksok.product.service.UserProductService;
import com.ssafy.yaksok.security.principal.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 기능: 내 영양제, DB에 없는 제품 찾기, 개인 등록(성분표)
 * 하는 일: 제품 검색·상세, 내 영양제 목록·등록·삭제, DB에 없는 제품 찾기 API.
 * 연결: ProductService, UserProductService, UserProductNotificationService, ProductLookupService, RateLimiter. 화면 features/my-supplements, scan, label
 * 주의: GET /search는 결과 개수 제한이 없고 성분까지 함께 읽는다 (FEATURES.md 문제 목록)
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final UserProductService userProductService;
    private final UserProductNotificationService userProductNotificationService;
    private final com.ssafy.yaksok.product.lookup.ProductLookupService productLookupService;
    private final com.ssafy.yaksok.global.ratelimit.RateLimiter rateLimiter;

    /**
     * 영양제 검색
     * GET /api/v1/products/search?keyword=비타민
     */
    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<ProductSearchResponse>>> searchProducts(
            @RequestParam String keyword) {
        log.info("영양제 검색 요청: keyword={}", keyword);
        List<ProductSearchResponse> results = productService.searchProducts(keyword);
        return ResponseUtil.ok(results);
    }

    /**
     * 영양제 상세 조회
     * GET /api/v1/products/{productId}
     */
    @GetMapping("/{productId}")
    public ResponseEntity<ApiResponse<ProductDetailResponse>> getProductDetail(
            @PathVariable Long productId) {
        log.info("영양제 상세 조회: productId={}", productId);
        ProductDetailResponse response = productService.getProductDetail(productId);
        return ResponseUtil.ok(response);
    }

    /**
     * 내 영양제 목록 조회
     * GET /api/v1/products/user
     * (인증 필요)
     */
    @GetMapping("/user")
    public ResponseEntity<ApiResponse<List<UserProductResponse>>> getUserProducts(
            @AuthenticationPrincipal UserPrincipal principal) {
        log.info("사용자 영양제 목록 조회: userId={}", principal.getUserId());
        List<UserProductResponse> userProducts = userProductService.getUserProducts(principal.getUserId());
        return ResponseUtil.ok(userProducts);
    }

    /**
     * 영양제 등록
     * POST /api/v1/products/user
     * (인증 필요)
     */
    @PostMapping("/user")
    public ResponseEntity<ApiResponse<Void>> registerUserProduct(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody RegisterUserProductRequest request) {
        log.info("영양제 등록 요청: userId={}, productId={}",
                principal.getUserId(), request.getProductId());

        userProductNotificationService.registerUserProductWithNotification(principal.getUserId(), request);

        return ResponseUtil.ok();
    }

    /**
     * DB에 없는 제품을 성분표에서 확인한 성분과 함께 등록
     * POST /api/v1/products/user/custom
     */
    @PostMapping("/user/custom")
    public ResponseEntity<ApiResponse<Long>> registerCustomProduct(
            @AuthenticationPrincipal UserPrincipal principal,
            @jakarta.validation.Valid @RequestBody com.ssafy.yaksok.product.dto.RegisterCustomProductRequest request) {
        log.info("DB에 없는 제품 등록 요청: userId={}, 성분 {}개", principal.getUserId(), request.getIngredients().size());
        return ResponseUtil.ok(userProductNotificationService.registerCustomProduct(principal.getUserId(), request));
    }

    /**
     * DB에 없는 제품 찾기: 우리 DB → 식약처 실시간 조회 → 인터넷 검색
     * POST /api/v1/products/lookup {"query": "제품명"}
     */
    @PostMapping("/lookup")
    public ResponseEntity<ApiResponse<com.ssafy.yaksok.product.lookup.ProductLookupService.LookupResponse>> lookup(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody java.util.Map<String, String> body) {
        // 외부 검색을 부르므로 사용자별로 묶는다: 3번 연속, 그 뒤 20초에 1번
        rateLimiter.check("lookup", principal.getUserId(), 3, java.time.Duration.ofSeconds(20));
        return ResponseUtil.ok(productLookupService.lookup(principal.getUserId(), body.get("query")));
    }

    /** 이름과 시간만으로 영양제를 등록하고 알림을 만든다 (성분 없음) */
    @PostMapping("/user/self")
    public ResponseEntity<ApiResponse<Void>> registerUserProductSelf(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody RegisterUserProductSelfRequest request) {
        log.info("영양제 등록 요청: userId={}, nickname={}",
                principal.getUserId(), request.getNickname());
        userProductNotificationService.registerUserProductSelf(principal.getUserId(), request);
        userProductNotificationService.registerNotification(principal.getUserId(), request);

        return ResponseUtil.ok();
    }

    /** 내 영양제 아이콘 모양 바꾸기 {"icon": "EYE"} */
    @PatchMapping("/user/{userProductId}/icon")
    public ResponseEntity<ApiResponse<Void>> changeIcon(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long userProductId,
            @RequestBody java.util.Map<String, String> body) {
        userProductService.changeIcon(principal.getUserId(), userProductId, body.get("icon"));
        return ResponseUtil.ok();
    }

    /**
     * 영양제 삭제
     * DELETE /api/v1/products/user/{userProductId}
     * (인증 필요)
     */
    @DeleteMapping("/user/{userProductId}")
    public ResponseEntity<ApiResponse<Void>> deleteUserProduct(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long userProductId) {
        log.info("영양제 삭제 요청: userId={}, userProductId={}",
                principal.getUserId(), userProductId);

        userProductService.deleteUserProduct(principal.getUserId(), userProductId);

        return ResponseUtil.ok();
    }
}