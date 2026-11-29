package com.ssafy.yaksok.analyze.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * 기능: 개인 등록(성분표)
 * 하는 일: 성분표를 해석한 결과. 맞춘 성분, 사전에 없어 넣지 않은 줄, 읽은 줄 전체.
 * 연결: LabelService가 만들고 화면 features/label이 보여 준다
 *
 * 성분표 해석 결과. 사용자가 화면에서 확인·수정한 뒤 등록한다.
 *
 * @param items     성분 사전과 맞은 성분 (함량은 성분의 기준 단위로 바꾼 값)
 * @param unmatched 숫자는 있지만 사전에 없는 줄. 추측하지 않고 사람에게 보여 준다
 * @param lines     읽은 줄 전체 (확인용)
 */
public record LabelParseResponse(List<Item> items, List<String> unmatched, List<String> lines) {

    /**
     * @param line        이 값이 나온 라벨 줄
     * @param labelAmount 라벨에 적힌 숫자
     * @param labelUnit   라벨에 적힌 단위
     */
    public record Item(Long ingredientId, String name, BigDecimal amount, String unit,
                       String line, BigDecimal labelAmount, String labelUnit,
                       BigDecimal maxAmount) {}
}
