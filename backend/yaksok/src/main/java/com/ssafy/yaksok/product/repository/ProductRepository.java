package com.ssafy.yaksok.product.repository;

import com.ssafy.yaksok.product.entity.Product;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * 기능: 내 영양제, 사진 분석, DB에 없는 제품 찾기
 * 하는 일: 제품 조회 (이름 그대로, 이름이 들어간 것, 여러 이름, 품목제조번호). 성분까지 함께 읽는다.
 */
public interface ProductRepository extends JpaRepository<Product, Long> {

    @EntityGraph(attributePaths = { "productIngredients", "productIngredients.ingredient" })
    Optional<Product> findByPrdlstNm(String prdlstNm);

    Optional<Product> findFirstByReportNo(String reportNo);

    List<Product> findTop5ByPrdlstNmContaining(String keyword);

    @EntityGraph(attributePaths = { "productIngredients", "productIngredients.ingredient" })
    List<Product> findByPrdlstNmContaining(String prdlstNm);

    @EntityGraph(attributePaths = { "productIngredients", "productIngredients.ingredient" })
    List<Product> findAllByPrdlstNmIn(java.util.Collection<String> names);
}
