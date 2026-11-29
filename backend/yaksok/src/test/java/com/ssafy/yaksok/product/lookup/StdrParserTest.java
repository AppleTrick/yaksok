package com.ssafy.yaksok.product.lookup;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 기능: DB에 없는 제품 찾기 — 시험
 * 하는 일: 식약처 기준·규격 해석과 하루 양 배수.
 */
class StdrParserTest {

    @Test
    void 기준규격에서_성분과_표시량을_뽑는다() {
        String stdr = """
                1. 성상 : 녹색의 경질캅셀
                2. 대장균군 : 음성
                4. 칼슘 : 표시량(285.9mg/1500mg)의 80~150%
                5. 비타민B1 : 표시량(1.875mg/1500mg)의 80~180%
                (2) 비타민C : 표시량(3,000 mg/ 1500mg)의 80~150% 이어야 한다.""";
        var r = StdrParser.parse(stdr, "1일 1회, 1회 3캡슐(1,500mg)을 물과 함께 섭취");
        assertThat(r.lines()).containsExactly("칼슘 285.9mg", "비타민B1 1.875mg", "비타민C 3,000mg");
        assertThat(r.dailyFactor()).isEqualTo(1);
    }

    @Test
    void 기준량이_1회분이면_하루_양으로_늘린다() {
        var r = StdrParser.parse("3. 비타민C : 표시량(100mg/3,000mg)의 80~150%", "1일 3회, 1회 1포(3g)를 물에 타서 섭취하십시오.");
        assertThat(r.dailyFactor()).isEqualTo(3);
    }

    @Test
    void 하루_양을_모르면_그대로() {
        var r = StdrParser.parse("3. 아연 : 표시량(8.5mg/1,000mg)", "적당량을 섭취하십시오");
        assertThat(r.dailyFactor()).isEqualTo(1);
    }
}
