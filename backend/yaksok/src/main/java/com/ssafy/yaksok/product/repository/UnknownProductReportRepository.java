package com.ssafy.yaksok.product.repository;

import com.ssafy.yaksok.product.entity.UnknownProductReport;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 기능: 개인 등록(성분표)
 * 하는 일: 못 찾은 제품 기록 저장.
 */
public interface UnknownProductReportRepository extends JpaRepository<UnknownProductReport, Long> {
}
