package com.ssafy.yaksok.ingredient.repository;

import com.ssafy.yaksok.ingredient.entity.IntakeUpperLimit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface IntakeUpperLimitRepository extends JpaRepository<IntakeUpperLimit, Long> {

    @Query("select u from IntakeUpperLimit u join fetch u.ingredient")
    List<IntakeUpperLimit> findAllWithIngredient();
}
