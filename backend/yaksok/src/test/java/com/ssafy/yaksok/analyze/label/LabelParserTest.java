package com.ssafy.yaksok.analyze.label;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 기능: 개인 등록(성분표) — 시험
 * 하는 일: 성분표 줄 해석 (별칭, 단위 환산, 한 글자 별칭, 안내 줄 제외).
 */
class LabelParserTest {

    private final LabelParser parser = new LabelParser(List.of(
            new LabelParser.Entry(1L, "비타민 C", "mg"),
            new LabelParser.Entry(2L, "비타민 D", "μg"),
            new LabelParser.Entry(3L, "아연", "mg"),
            new LabelParser.Entry(4L, "비타민 B1", "mg"),
            new LabelParser.Entry(5L, "인", "mg"),
            new LabelParser.Entry(6L, "프로바이오틱스", "CFU"),
            new LabelParser.Entry(7L, "칼슘", "mg")));

    @Test
    void 성분표_줄을_성분_함량_단위로_바꾼다() {
        var r = parser.parse(List.of(
                "영양·기능정보",
                "1일 섭취량 1정(1,200mg)당",
                "비타민C 1,000mg (1,000%)",
                "비타민 D 10㎍ 100%",
                "아연 8.5 mg"));

        assertThat(r.items()).extracting(LabelParser.Item::name).containsExactly("비타민 C", "비타민 D", "아연");
        assertThat(r.items().get(0).amount()).isEqualByComparingTo("1000");
        assertThat(r.items().get(1).unit()).isEqualTo("μg");
        assertThat(r.items().get(2).amount()).isEqualByComparingTo("8.5");
    }

    @Test
    void 별칭과_단위를_사전_기준으로_맞춘다() {
        var r = parser.parse(List.of("티아민 1.2mg", "비타민D 1000IU", "칼슘 0.3g", "프로바이오틱스 100억 CFU"));

        assertThat(r.items()).extracting(LabelParser.Item::name)
                .containsExactly("비타민 B1", "비타민 D", "칼슘", "프로바이오틱스");
        assertThat(r.items().get(1).amount()).isEqualByComparingTo("25");          // 1000IU × 0.025μg
        assertThat(r.items().get(2).amount()).isEqualByComparingTo("300");         // 0.3g → mg
        assertThat(r.items().get(3).amount()).isEqualByComparingTo(new BigDecimal("10000000000"));
    }

    @Test
    void 사전에_없는_이름은_추측하지_않고_따로_돌려준다() {
        var r = parser.parse(List.of("인삼농축액 300mg", "그린티추출물 250mg", "인 100mg"));

        // "인"은 한 글자라 정확히 같은 줄에서만 인정한다 ("인삼농축액"이 "인"으로 잡히지 않음)
        assertThat(r.items()).extracting(LabelParser.Item::name).containsExactly("인");
        assertThat(r.unmatched()).containsExactly("인삼농축액 300mg", "그린티추출물 250mg");
    }

    @Test
    void 표의_안내_줄은_사전에_없는_줄로_보이지_않는다() {
        var r = parser.parse(List.of("총 내용량60정(1,200mg × 60정) 1일섭취량1정(1,200mg)당", "녹차추출물300mg"));

        assertThat(r.items()).isEmpty();
        assertThat(r.unmatched()).containsExactly("녹차추출물300mg");
    }
}
