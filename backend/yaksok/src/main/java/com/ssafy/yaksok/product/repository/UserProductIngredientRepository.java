package com.ssafy.yaksok.product.repository;

import com.ssafy.yaksok.product.entity.UserProductIngredient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * 기능: 개인 등록(성분표)
 * 하는 일: 내 제품 성분 조회와 지우기.
 */
public interface UserProductIngredientRepository extends JpaRepository<UserProductIngredient, Long> {

    @Query("""
                select upi from UserProductIngredient upi join fetch upi.ingredient
                where upi.userProduct.id in :userProductIds
                order by upi.id
            """)
    List<UserProductIngredient> findByUserProductIds(@Param("userProductIds") List<Long> userProductIds);

    @Modifying
    @Query("delete from UserProductIngredient upi where upi.userProduct.id = :userProductId")
    void deleteAllByUserProductId(@Param("userProductId") Long userProductId);
}
