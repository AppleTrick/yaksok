package com.ssafy.yaksok.product.lookup;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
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
import java.util.List;

/**
 * 기능: DB에 없는 제품 찾기
 * 하는 일: 식품안전나라 Open API(C003)에 제품명으로 묻는다. 키가 없거나 실패하면 빈 목록.
 * 연결: ProductLookupService. 설정 foodsafety.api-key
 * 주의: API 주소가 코드에 있다. 키가 들어간 주소는 로그에 남기지 않는다
 *
 * 식품안전나라 Open API: 건강기능식품 품목제조신고(C003)를 제품명으로 찾는다 (부분 일치).
 * 키(FOODSAFETY_API_KEY)가 없으면 빈 목록. 실패해도 빈 목록 (찾기 단계 하나를 건너뛸 뿐 분석을 막지 않는다).
 */
@Slf4j
@Component
public class FoodSafetyClient {

    public record MfdsProduct(String name, String manufacturer, String reportNo, String intakeMethod,
                              String function, String caution, String standard) {}

    private static final String BASE = "http://openapi.foodsafetykorea.go.kr/api/";
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper mapper = new ObjectMapper();
    private final String key;

    /** 인증키를 받는다 */
    public FoodSafetyClient(@Value("${foodsafety.api-key:}") String key) {
        this.key = key == null ? "" : key.trim();
    }

    /** 키가 있는지 */
    public boolean enabled() {
        return !key.isEmpty();
    }

    /** 제품명 부분 일치로 10개까지 찾는다 */
    public List<MfdsProduct> searchByName(String name) {
        if (!enabled() || name == null || name.isBlank()) return List.of();
        String url = BASE + key + "/C003/json/1/10/PRDLST_NM=" + URLEncoder.encode(name.trim(), StandardCharsets.UTF_8);
        try {
            HttpResponse<String> res = http.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8)).GET().build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            JsonNode root = mapper.readTree(res.body()).path("C003");
            List<MfdsProduct> out = new ArrayList<>();
            for (JsonNode r : root.path("row")) {
                out.add(new MfdsProduct(r.path("PRDLST_NM").asText(), r.path("BSSH_NM").asText(), r.path("PRDLST_REPORT_NO").asText(),
                        r.path("NTK_MTHD").asText(), r.path("PRIMARY_FNCLTY").asText(), r.path("IFTKN_ATNT_MATR_CN").asText(),
                        r.path("STDR_STND").asText()));
            }
            return out;
        } catch (Exception e) {
            // 키가 들어간 주소는 로그에 남기지 않는다
            log.warn("식약처 조회 실패: {}", e.getClass().getSimpleName());
            return List.of();
        }
    }
}
