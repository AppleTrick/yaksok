package com.ssafy.yaksok.disease.controller;

import com.ssafy.yaksok.disease.entity.Disease;
import com.ssafy.yaksok.disease.service.DiseaseService;
import com.ssafy.yaksok.global.dto.ApiResponse;
import com.ssafy.yaksok.global.util.ResponseUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 기능: 질환
 * 하는 일: 질환 목록 API (내 정보에서 고르는 55개).
 * 연결: DiseaseService. 화면 mypage/edit
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/diseases")
public class DiseaseController {

    private final DiseaseService diseaseService;

    /** 질환 전체 목록 */
    @GetMapping("")
    public ResponseEntity<ApiResponse<List<Disease>>> getDisease(){
        return ResponseUtil.ok(diseaseService.findAllDisease());
    }
}
