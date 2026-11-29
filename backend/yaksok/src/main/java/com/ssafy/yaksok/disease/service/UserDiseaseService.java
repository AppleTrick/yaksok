package com.ssafy.yaksok.disease.service;

import com.ssafy.yaksok.disease.entity.Disease;
import com.ssafy.yaksok.disease.repository.UserDiseaseRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 기능: 질환
 * 하는 일: 사용자의 질환 목록을 돌려준다.
 */
@AllArgsConstructor
@Service
public class UserDiseaseService {
    private final UserDiseaseRepository userDiseaseRepository;

    /** 사용자 한 명의 질환 목록 */
    public List<Disease> getUserDisease(long userId){
        return userDiseaseRepository.findDiseasesByUserId(userId);
    }
}
