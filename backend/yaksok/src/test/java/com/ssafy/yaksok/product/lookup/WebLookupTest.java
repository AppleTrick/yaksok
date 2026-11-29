package com.ssafy.yaksok.product.lookup;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 기능: DB에 없는 제품 찾기 — 시험
 * 하는 일: 같은 제품 판단, 쓰지 않는 사이트, robots.txt, HTML 줄 바꾸기, 판매처 제목 읽기.
 */
class WebLookupTest {

    @Test
    void 같은_제품인지_글자와_숫자로_본다() {
        String name = "나우푸드 비타민D3 5000IU";
        assertThat(WebProductSearcher.NameMatch.score(name, "나우푸드 비타민D-3, 5,000 IU (120 소프트젤)")).isGreaterThanOrEqualTo(0.45);
        assertThat(WebProductSearcher.NameMatch.numbersAgree(name, "나우푸드 비타민D-3, 5,000 IU (120 소프트젤)")).isTrue();
        // 숫자가 다르면 다른 제품 (5000 vs 1000)
        assertThat(WebProductSearcher.NameMatch.numbersAgree(name, "나우푸드 비타민D-3, 1,000 IU")).isFalse();
    }

    @Test
    void 함량_출처로_쓰지_않는_사이트는_뺀다() {
        assertThat(WebProductSearcher.skipped("https://www.coupang.com/vp/products/1")).isTrue();
        assertThat(WebProductSearcher.skipped("https://namu.wiki/w/x")).isTrue();
        assertThat(WebProductSearcher.skipped("https://www.vitatra.com/item/1")).isFalse();
    }

    @Test
    void robots_txt의_모두_대상_금지_경로() {
        List<String> d = WebClients.parseRobots("User-agent: Googlebot\nDisallow: /a\n\nUser-agent: *\nDisallow: /cart\nDisallow: /search # 검색\n");
        assertThat(d).containsExactly("/cart", "/search");
    }

    @Test
    void HTML을_줄_단위_글자로() {
        List<String> lines = WebClients.htmlToLines("<html><head><title>x</title></head><body><script>var a=1</script>"
                + "<table><tr><td>비타민 C</td><td>500mg</td></tr><tr><td>아연</td><td>8.5&nbsp;mg</td></tr></table></body></html>");
        assertThat(lines).containsExactly("비타민 C 500mg", "아연 8.5 mg");
    }

    @Test
    void 성분표_근처만_자른다() {
        List<String> lines = new java.util.ArrayList<>();
        for (int i = 0; i < 50; i++) lines.add("메뉴 " + i);
        lines.add("영양·기능정보");
        lines.add("비타민C 500mg");
        assertThat(WebProductSearcher.section(lines)).contains("비타민C 500mg").doesNotContain("메뉴 0");
    }

    @Test
    void 브랜드가_다른_식약처_제품을_고르지_않는다() {
        var other = new FoodSafetyClient.MfdsProduct("익스트림 비타민D3 5000IU", "(주)다른회사", "1", "", "", "", "");
        assertThat(ProductLookupService.sameProduct("나우푸드 비타민D3 5000IU", "나우푸드", other)).isFalse();
        var same = new FoodSafetyClient.MfdsProduct("비타민D3 5000IU", "나우푸드코리아", "2", "", "", "", "");
        assertThat(ProductLookupService.sameProduct("나우푸드 비타민D3 5000IU", "나우푸드", same)).isTrue();
        var exact = new FoodSafetyClient.MfdsProduct("아이솔루션 트리플맥스", "(주)서흥", "3", "", "", "", "");
        assertThat(ProductLookupService.sameProduct("아이솔루션 트리플맥스", "아이솔루션", exact)).isTrue();
    }

    @Test
    void 판매처_제목에서_함량을_읽는다() {
        var parser = new com.ssafy.yaksok.analyze.label.LabelParser(List.of(
                new com.ssafy.yaksok.analyze.label.LabelParser.Entry(3L, "비타민 D", "μg"),
                new com.ssafy.yaksok.analyze.label.LabelParser.Entry(2L, "비타민 C", "mg")));
        var a = WebProductSearcher.readText("Solgar (솔가), 비타민D3, 10mcg(400IU), 소프트젤 250정", parser);
        assertThat(a).hasSize(1);
        assertThat(a.get(0).amount()).isEqualByComparingTo("10");
        var b = WebProductSearcher.readText("나우푸드 비타민 D3 5,000IU 120정", parser);
        assertThat(b.get(0).amount()).isEqualByComparingTo("125");   // 5,000 IU × 0.025
    }
}
