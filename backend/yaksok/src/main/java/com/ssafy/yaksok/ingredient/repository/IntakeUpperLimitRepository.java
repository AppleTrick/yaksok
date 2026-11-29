package com.ssafy.yaksok.ingredient.repository;

import com.ssafy.yaksok.ingredient.entity.IntakeUpperLimit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/**
 * 기능: 과다 섭취 판단
 * 하는 일: 상한섭취량 전체를 성분과 함께 읽는다.
 */
public interface IntakeUpperLimitRepository extends JpaRepository<IntakeUpperLimit, Long> {

    @Query("select u from IntakeUpperLimit u join fetch u.ingredient")
    List<IntakeUpperLimit> findAllWithIngredient();
}
