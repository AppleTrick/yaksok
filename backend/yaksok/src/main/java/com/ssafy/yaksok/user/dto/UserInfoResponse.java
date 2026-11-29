package com.ssafy.yaksok.user.dto;

import com.ssafy.yaksok.disease.entity.Disease;
import com.ssafy.yaksok.product.dto.UserProductResponse;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/**
 * 기능: 계정
 * 하는 일: 내 정보 화면 응답. 기본 정보, 내 질환, 고를 수 있는 질환 전체.
 */
@Getter
@AllArgsConstructor
public class UserInfoResponse {

    private UserDataResponse userDataResponse;
    private List<Disease> userDiseases;
    private List<Disease> allDiseases;
    private List<UserProductResponse> userProducts;
}
