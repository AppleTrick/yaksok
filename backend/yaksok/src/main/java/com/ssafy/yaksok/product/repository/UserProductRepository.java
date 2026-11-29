package com.ssafy.yaksok.product.repository;

import com.ssafy.yaksok.product.dto.UserProductResponse;
import com.ssafy.yaksok.product.entity.UserProduct;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

/**
 * 기능: 내 영양제
 * 하는 일: 내 영양제 조회 (목록, 이름 중복 확인).
 */
public interface UserProductRepository extends JpaRepository<UserProduct, Long> {
    @Query("""
                select new com.ssafy.yaksok.product.dto.UserProductResponse(
                    up.id,
                    p.id,
                    p.prdlstNm,
                    up.nickname,
                    up.dailyDose,
                    up.doseAmount,
                    up.doseUnit,
                    up.active
                )
                from UserProduct up
                left join up.product p
                where up.user.id = :userId
            """)
    List<UserProductResponse> findUserProducts(Long userId);

    Optional<UserProduct> findByUserIdAndNickname(Long userId, String nickname);

    boolean existsByUserIdAndNickname(Long userId, String nickname);

    List<UserProduct> findAllByUserId(Long userId);
}
