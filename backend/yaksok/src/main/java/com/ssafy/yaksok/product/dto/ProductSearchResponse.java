package com.ssafy.yaksok.product.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 기능: 내 영양제
 * 하는 일: 제품 검색 결과 한 줄.
 *
 * 영양제 검색 결과 응답 DTO
 */
@Getter
@AllArgsConstructor
public class ProductSearchResponse {

    private Long productId;
    private String productName;
}