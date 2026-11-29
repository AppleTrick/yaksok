package com.ssafy.yaksok.disease.service;

import com.ssafy.yaksok.disease.entity.Disease;
import com.ssafy.yaksok.disease.repository.DiseaseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 기능: 질환
 * 하는 일: 질환 목록을 돌려준다.
 */
@RequiredArgsConstructor
@Service
public class DiseaseService {

    public final DiseaseRepository diseaseRepository;

    /** 질환 전체 목록 */
    public List<Disease> findAllDisease(){
        return diseaseRepository.findAll();
    }
}
