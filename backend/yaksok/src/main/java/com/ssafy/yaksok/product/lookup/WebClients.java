package com.ssafy.yaksok.product.lookup;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.text.StringEscapeUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 기능: DB에 없는 제품 찾기
 * 하는 일: NAVER API HUB 웹문서 검색과 페이지 글자 가져오기. robots.txt가 막지 않는 곳만 가져온다.
 * 연결: WebProductSearcher. 설정 naver.client-id/secret
 *
 * 인터넷 검색에 쓰는 두 가지: NAVER API HUB 웹문서 검색, 페이지 글자 가져오기.
 * 페이지는 robots.txt가 막지 않는 곳만, 크기·시간을 제한해 가져온다. 사실 정보(성분·함량)만 쓰고 저장하지 않는다.
 */
@Slf4j
@Component
public class WebClients {

    public record SearchHit(String title, String url, String description) {}

    static final String USER_AGENT = "YaksokBot/1.0 (+https://yaksok.changhee.dev)";
    private static final int MAX_PAGE_BYTES = 1_500_000;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NORMAL).build();
    private final ObjectMapper mapper = new ObjectMapper();
    private final String clientId;
    private final String clientSecret;
    private final Map<String, List<String>> robotsCache = new ConcurrentHashMap<>();

    /** API HUB 키를 받는다 */
    public WebClients(@Value("${naver.client-id:}") String clientId, @Value("${naver.client-secret:}") String clientSecret) {
        this.clientId = clientId == null ? "" : clientId.trim();
        this.clientSecret = clientSecret == null ? "" : clientSecret.trim();
    }

    /** 키가 있는지 */
    public boolean enabled() {
        return !clientId.isEmpty() && !clientSecret.isEmpty();
    }

    /** NAVER API HUB 웹문서 검색 (네이버 쇼핑 검색 API는 2026-07-31 종료) */
    public List<SearchHit> searchWeb(String query, int display) {
        if (!enabled()) return List.of();
        String url = "https://naverapihub.apigw.ntruss.com/search/v1/webkr?format=json&display=" + display
                + "&query=" + URLEncoder.encode(query, StandardCharsets.UTF_8);
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(6))
                    .header("X-NCP-APIGW-API-KEY-ID", clientId).header("X-NCP-APIGW-API-KEY", clientSecret).GET().build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (res.statusCode() != 200) {
                log.warn("웹 검색 실패: HTTP {}", res.statusCode());
                return List.of();
            }
            List<SearchHit> out = new ArrayList<>();
            for (JsonNode it : mapper.readTree(res.body()).path("items")) {
                out.add(new SearchHit(plain(it.path("title").asText()), it.path("link").asText(), plain(it.path("description").asText())));
            }
            return out;
        } catch (Exception e) {
            log.warn("웹 검색 실패: {}", e.getClass().getSimpleName());
            return List.of();
        }
    }

    /** 페이지를 줄 단위 글자로. robots.txt가 막거나 실패하면 빈 목록 */
    public List<String> fetchLines(String url) {
        try {
            URI uri = URI.create(url);
            if (!"https".equals(uri.getScheme()) && !"http".equals(uri.getScheme())) return List.of();
            if (!robotsAllows(uri)) {
                log.info("robots.txt가 막음: {}", uri.getHost());
                return List.of();
            }
            HttpRequest req = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(7)).header("User-Agent", USER_AGENT)
                    .header("Accept-Language", "ko-KR,ko;q=0.9").GET().build();
            HttpResponse<byte[]> res = http.send(req, HttpResponse.BodyHandlers.ofByteArray());
            if (res.statusCode() != 200) return List.of();
            byte[] body = res.body();
            String html = new String(body, 0, Math.min(body.length, MAX_PAGE_BYTES), StandardCharsets.UTF_8);
            return htmlToLines(html);
        } catch (Exception e) {
            log.info("페이지 가져오기 실패: {}", e.getClass().getSimpleName());
            return List.of();
        }
    }

    /** HTML을 줄 단위 글자로 바꾼다 (스크립트·스타일 제거) */
    static List<String> htmlToLines(String html) {
        String s = html.replaceAll("(?is)<(script|style|noscript|svg|head)[^>]*>.*?</\\1>", " ")
                .replaceAll("(?i)<(br|/p|/div|/li|/tr|/h[1-6]|/table|/dt|/dd)[^>]*>", "\n")
                .replaceAll("(?i)</t[dh]>", " ")
                .replaceAll("<[^>]+>", " ");
        s = StringEscapeUtils.unescapeHtml4(s);
        return Arrays.stream(s.split("\\n")).map(l -> l.replaceAll("[\\s\\u00a0]+", " ").trim())
                .filter(l -> !l.isEmpty() && l.length() < 300).toList();
    }

    /** 아주 단순한 robots.txt 확인: User-agent: * 의 Disallow 접두어만 본다 */
    boolean robotsAllows(URI uri) {
        List<String> disallow = robotsCache.computeIfAbsent(uri.getScheme() + "://" + uri.getHost(), base -> {
            try {
                HttpResponse<String> r = http.send(HttpRequest.newBuilder(URI.create(base + "/robots.txt"))
                        .timeout(Duration.ofSeconds(4)).header("User-Agent", USER_AGENT).GET().build(),
                        HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                return r.statusCode() == 200 ? parseRobots(r.body()) : List.of();
            } catch (Exception e) {
                return List.of();
            }
        });
        String path = uri.getRawPath() == null || uri.getRawPath().isEmpty() ? "/" : uri.getRawPath();
        return disallow.stream().noneMatch(d -> d.equals("/") || (!d.isEmpty() && path.startsWith(d)));
    }

    /** robots.txt에서 모든 봇 대상 금지 경로를 뽑는다 */
    static List<String> parseRobots(String txt) {
        List<String> out = new ArrayList<>();
        boolean forAll = false;
        for (String raw : txt.split("\\r?\\n")) {
            String line = raw.replaceAll("#.*$", "").trim();
            if (line.isEmpty()) continue;
            String lower = line.toLowerCase();
            if (lower.startsWith("user-agent:")) forAll = line.substring(11).trim().equals("*");
            else if (forAll && lower.startsWith("disallow:")) out.add(line.substring(9).trim());
        }
        return out;
    }

    /** 검색 결과의 태그와 HTML 기호를 지운다 */
    private static String plain(String s) {
        return StringEscapeUtils.unescapeHtml4(s.replaceAll("<[^>]+>", "")).trim();
    }
}
