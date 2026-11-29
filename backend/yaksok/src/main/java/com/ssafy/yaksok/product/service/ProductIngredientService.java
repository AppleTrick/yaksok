package com.ssafy.yaksok.product.service;

import com.ssafy.yaksok.product.dto.ProductIngredientResponse;
import com.ssafy.yaksok.product.repository.ProductIngredientRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 기능: 내 영양제
 * 하는 일: 여러 제품의 성분을 한 번에 돌려준다.
 */
@Service
@AllArgsConstructor
public class ProductIngredientService {

    private final ProductIngredientRepository productIngredientRepository;

    /** 제품 번호들의 성분 전부 */
    public List<ProductIngredientResponse>  findIngredientsByProductIds(List<Long> productIds){
        return productIngredientRepository.findIngredientsByProductIds(productIds);
    }
}
