package com.ssafy.yaksok.product.lookup;

import com.ssafy.yaksok.global.common.llm.prompt.PromptTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 기능: DB에 없는 제품 찾기
 * 하는 일: 페이지 글자에서 성분 행만 골라 나누게 하는 AI 프롬프트. 결과는 원문 대조로 다시 확인한다.
 * 연결: WebProductSearcher.readIngredients
 *
 * 인터넷 페이지 글자에서 성분표 행만 골라 나누게 한다. AI는 "읽기"만 한다.
 * 결과의 숫자는 그대로 믿지 않고, 원문 줄에 실제로 있는지 {@link WebProductSearcher}가 다시 확인한다.
 */
@Component
public class WebIngredientPrompt implements PromptTemplate {

    /** 제품명과 페이지 글자를 넣어 프롬프트를 만든다 */
    @Override
    public String build(Map<String, Object> p) {
        return """
                아래는 영양제 상품 페이지에서 가져온 글자다. 제품: "%s"
                이 제품의 영양·기능정보(Supplement Facts) 표에 있는 성분 행만 골라라.

                규칙:
                - 각 행의 "line"에는 아래 글자에 있는 줄을 한 글자도 바꾸지 말고 그대로 옮긴다.
                - "amount"와 "unit"은 그 줄에 적힌 숫자와 단위를 그대로 쓴다. 계산하거나 추측하지 않는다.
                - 1일 섭취량(또는 1회 제공량) 기준 함량만. %%(기준치 대비)는 넣지 않는다.
                - 성분표가 없거나 이 제품이 아니면 빈 배열.
                - JSON만 출력: {"rows":[{"line":"...","name":"...","amount":"...","unit":"..."}],"basis":"1일 섭취량 | 1회 제공량 | 모름"}

                ----- 페이지 글자 -----
                %s
                """.formatted(p.get("product"), p.get("text"));
    }

    /** 프롬프트 이름 */
    @Override
    public String getName() {
        return "web-ingredient-rows";
    }
}
