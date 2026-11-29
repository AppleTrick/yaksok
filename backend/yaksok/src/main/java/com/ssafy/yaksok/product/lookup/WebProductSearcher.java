package com.ssafy.yaksok.product.lookup;

import com.ssafy.yaksok.analyze.label.LabelParser;
import com.ssafy.yaksok.global.common.llm.prompt.LLMServiceFacade;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 기능: DB에 없는 제품 찾기
 * 하는 일: 인터넷에서 같은 제품을 찾아 성분과 함량을 읽는다. 페이지를 못 가져오면 검색 결과 제목·설명에서 읽는다.
 * 연결: ProductLookupService, WebClients, LabelParser, LLMServiceFacade
 * 주의: 봇 확인은 우회하지 않는다. 블로그·카페·위키·수집 금지 사이트는 함량 출처로 쓰지 않는다
 *
 * 식약처에 없는 제품을 인터넷에서 찾는다.
 *
 * <pre>
 * 1. 웹문서 검색 (NAVER API HUB)  "제품명 영양기능정보"
 * 2. 같은 제품인지: 제목과 제품명 글자 겹침 + 제품명의 숫자(3000 등)가 제목에 있어야 함. 함량 출처로 쓰지 않는 사이트는 뺌
 * 3. 페이지 글자에서 성분표 근처만 잘라
 * 4. 규칙으로 먼저 읽고(성분 사전), 못 읽으면 AI로 행을 나눔 → 각 행이 원문에 그대로 있는지 확인 → 같은 규칙으로 다시 읽음
 * 5. 다른 페이지에서도 같은 값이면 신뢰 높음
 * </pre>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WebProductSearcher {

    public record Finding(String title, String url, List<LabelParser.Item> items, String confidence, List<String> otherUrls) {}

    /** 함량의 출처로 쓰지 않는 곳: 약관상 수집 금지, 가격 비교, 위키, 블로그·카페, 검색 결과 페이지 */
    private static final Set<String> SKIP_HOSTS = Set.of("coupang.com", "namu.wiki", "blog.naver.com", "cafe.naver.com",
            "enuri.com", "danawa.com", "tistory.com", "youtube.com", "instagram.com", "search.11st.co.kr", "search.shopping.naver.com");
    private static final Pattern SECTION = Pattern.compile("영양[·ㆍ\\s]*기능\\s*정보|영양\\s*정보|영양성분|Supplement\\s*Facts|1일\\s*섭취량|Serving\\s*Size", Pattern.CASE_INSENSITIVE);
    private static final Pattern DIGITS = Pattern.compile("[0-9][0-9,]*");

    private final WebClients web;
    private final LLMServiceFacade llm;
    private final WebIngredientPrompt prompt;

    /** 검색 키가 있는지 */
    public boolean enabled() {
        return web.enabled();
    }

    /** 같은 제품 페이지를 골라 성분을 읽는다. 두 곳이 같은 값이면 신뢰 높음 */
    public Finding find(String productName, LabelParser parser) {
        List<WebClients.SearchHit> hits = web.searchWeb(productName + " 영양기능정보", 10);
        List<WebClients.SearchHit> sameProduct = hits.stream()
                .filter(h -> !skipped(h.url()))
                .filter(h -> NameMatch.score(productName, h.title()) >= 0.7 && NameMatch.numbersAgree(productName, h.title()))
                .sorted((a, b) -> Double.compare(NameMatch.score(productName, b.title()), NameMatch.score(productName, a.title())))
                .limit(4).toList();
        log.info("인터넷 검색: 결과 {}개, 같은 제품으로 본 것 {}개", hits.size(), sameProduct.size());

        List<Finding> found = new ArrayList<>();
        for (WebClients.SearchHit h : sameProduct) {
            List<String> lines = web.fetchLines(h.url());
            if (lines.isEmpty()) continue;
            List<LabelParser.Item> items = readIngredients(productName, section(lines), lines, parser);
            if (items.size() >= 1) found.add(new Finding(h.title(), h.url(), items, "mid", List.of()));
            if (found.size() >= 2) break;
        }
        if (found.isEmpty()) return fromSnippets(productName, parser);
        Finding best = found.get(0);
        // 두 번째 페이지와 같은 성분·함량이 2개 이상이면 신뢰 높음
        if (found.size() > 1 && agreeing(best.items(), found.get(1).items()) >= 2) {
            return new Finding(best.title(), best.url(), best.items(), "high", List.of(found.get(1).url()));
        }
        return best;
    }

    /**
     * 페이지를 못 가져올 때(봇 확인, robots.txt 금지): 검색 API가 돌려준 제목·설명만으로 읽는다.
     * 판매처 제목은 "Solgar (솔가), 비타민D3, 10mcg(400IU)"처럼 함량을 정해진 꼴로 적는다.
     * 블로그·카페는 여러 제품이 섞여 쓰지 않는다. 같은 성분·함량을 말하는 서로 다른 사이트 수로 신뢰를 정한다.
     */
    Finding fromSnippets(String productName, LabelParser parser) {
        List<WebClients.SearchHit> hits = new ArrayList<>(web.searchWeb(productName, 10));
        hits.addAll(web.searchWeb(productName + " 함량", 10));
        Map<String, LabelParser.Item> byKey = new java.util.LinkedHashMap<>();
        Map<String, Set<String>> hosts = new java.util.HashMap<>();
        String firstUrl = null;
        for (WebClients.SearchHit h : hits) {
            String host = host(h.url());
            if (host == null || host.contains("blog") || host.contains("cafe") || host.endsWith("namu.wiki")) continue;
            if (NameMatch.score(productName, h.title()) < 0.7 || !NameMatch.numbersAgree(productName, h.title())) continue;
            for (LabelParser.Item it : readText(h.title() + "\n" + h.description(), parser)) {
                String key = it.ingredientId() + "|" + it.amount().stripTrailingZeros().toPlainString();
                byKey.putIfAbsent(key, it);
                hosts.computeIfAbsent(key, k -> new java.util.HashSet<>()).add(host);
                if (firstUrl == null) firstUrl = h.url();
            }
        }
        if (byKey.isEmpty()) return null;
        // 성분마다 가장 많은 사이트가 말한 값 하나만
        Map<Long, String> bestKey = new java.util.HashMap<>();
        for (String k : byKey.keySet()) {
            Long id = byKey.get(k).ingredientId();
            String cur = bestKey.get(id);
            if (cur == null || hosts.get(k).size() > hosts.get(cur).size()) bestKey.put(id, k);
        }
        List<LabelParser.Item> items = bestKey.values().stream().map(byKey::get).toList();
        int minSites = bestKey.values().stream().mapToInt(k -> hosts.get(k).size()).min().orElse(0);
        log.info("검색 결과 글자로 읽음: 성분 {}개, 같은 값을 말한 사이트 최소 {}곳", items.size(), minSites);
        return new Finding(productName, firstUrl, items, minSites >= 2 ? "high" : "mid", List.of());
    }

    /** 제목·설명 한 덩어리를 쉼표·괄호로 나눠, 앞의 브랜드 낱말을 하나씩 떼며 성분 사전으로 읽는다 */
    static List<LabelParser.Item> readText(String text, LabelParser parser) {
        List<String> candidates = new ArrayList<>();
        for (String part : text.split("[\\n|;]")) {
            String p = part.replaceAll("\\(([0-9][0-9,.]*\\s*(?:IU|iu))\\)", " ").replaceAll("\\s+", " ").trim();
            String[] words = p.split(" ");
            for (int drop = 0; drop < Math.min(words.length, 4); drop++) {
                candidates.add(String.join(" ", java.util.Arrays.copyOfRange(words, drop, words.length)).replaceAll(",\\s+", " ").trim());
            }
        }
        return parser.parse(candidates).items();
    }

    /** 주소에서 사이트 이름만 */
    private static String host(String url) {
        try {
            return URI.create(url).getHost();
        } catch (Exception e) {
            return null;
        }
    }

    /** 규칙으로 먼저 읽고, 못 읽으면 AI로 행을 나눈 뒤 원문에 있는 줄만 받는다 */
    List<LabelParser.Item> readIngredients(String productName, List<String> section, List<String> allLines, LabelParser parser) {
        LabelParser.Result byRule = parser.parse(section);
        if (byRule.items().size() >= 2) return byRule.items();
        try {
            String text = String.join("\n", section);
            WebRows rows = llm.query(prompt, Map.of("product", productName, "text", text.length() > 6000 ? text.substring(0, 6000) : text),
                    WebRows.class, 0.0);
            String page = String.join("\n", allLines);
            List<String> verified = new ArrayList<>();
            for (WebRows.Row r : rows == null || rows.getRows() == null ? List.<WebRows.Row>of() : rows.getRows()) {
                // AI가 옮긴 줄이 페이지에 그대로 있고, 숫자와 단위가 그 줄 안에 있을 때만 쓴다
                if (r.getLine() == null || r.getAmount() == null || r.getUnit() == null) continue;
                if (!page.contains(r.getLine().trim())) continue;
                if (!r.getLine().contains(r.getAmount().trim()) || !r.getLine().contains(r.getUnit().trim())) continue;
                verified.add(r.getName() + " " + r.getAmount().trim() + r.getUnit().trim());
            }
            return parser.parse(verified).items();
        } catch (Exception e) {
            log.info("AI 행 나누기 실패: {}", e.getClass().getSimpleName());
            return byRule.items();
        }
    }

    /** 성분표 표지어 근처만 (없으면 앞부분) */
    static List<String> section(List<String> lines) {
        for (int i = 0; i < lines.size(); i++) {
            if (SECTION.matcher(lines.get(i)).find()) {
                return lines.subList(Math.max(0, i - 3), Math.min(lines.size(), i + 80));
            }
        }
        return lines.subList(0, Math.min(lines.size(), 200));
    }

    /** 함량 출처로 쓰지 않는 사이트인지 */
    static boolean skipped(String url) {
        try {
            String host = URI.create(url).getHost();
            return host == null || SKIP_HOSTS.stream().anyMatch(s -> host.equals(s) || host.endsWith("." + s));
        } catch (Exception e) {
            return true;
        }
    }

    /** 두 결과에서 같은 성분·함량 개수 */
    private static int agreeing(List<LabelParser.Item> a, List<LabelParser.Item> b) {
        int n = 0;
        for (LabelParser.Item x : a) {
            for (LabelParser.Item y : b) {
                if (x.ingredientId().equals(y.ingredientId()) && x.amount().compareTo(y.amount()) == 0) n++;
            }
        }
        return n;
    }

    @Getter
    @NoArgsConstructor
    public static class WebRows {
        private List<Row> rows;
        private String basis;

        @Getter
        @NoArgsConstructor
        public static class Row {
            private String line;
            private String name;
            private String amount;
            private String unit;
        }
    }

    /** 제품명 비교 (글자 두 개씩 겹치는 정도) */
    static final class NameMatch {
        /** 만들지 않는 도우미 클래스 */
        private NameMatch() {
        }

        /** 제품명 글자가 제목에 얼마나 들었나 (0~1) */
        static double score(String a, String b) {
            Set<String> x = bigrams(a), y = bigrams(b);
            if (x.isEmpty() || y.isEmpty()) return 0;
            long common = x.stream().filter(y::contains).count();
            return (double) common / x.size();   // 제품명 글자가 제목에 얼마나 들었나
        }

        /** 제품명에 숫자(함량, 개수)가 있으면 제목에도 있어야 한다 (메가도스C 3000 vs 1000 구분) */
        static boolean numbersAgree(String name, String title) {
            String t = title.replace(",", "");
            return DIGITS.matcher(name).results().map(m -> m.group().replace(",", ""))
                    .filter(d -> d.length() >= 2).allMatch(t::contains);
        }

        /** 글자를 두 개씩 끊은 집합 */
        private static Set<String> bigrams(String s) {
            String k = s.toLowerCase().replaceAll("[^0-9a-z가-힣]", "");
            Set<String> out = new java.util.HashSet<>();
            for (int i = 0; i + 1 < k.length(); i++) out.add(k.substring(i, i + 2));
            return out;
        }
    }
}
