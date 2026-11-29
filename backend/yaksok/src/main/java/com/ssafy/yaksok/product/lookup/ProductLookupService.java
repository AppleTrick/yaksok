package com.ssafy.yaksok.product.lookup;

import com.ssafy.yaksok.analyze.dto.SupplementAnalysisResponse.CandidateInfo;
import com.ssafy.yaksok.analyze.label.LabelParser;
import com.ssafy.yaksok.analyze.service.OcrAnalysisService;
import com.ssafy.yaksok.ingredient.entity.Ingredient;
import com.ssafy.yaksok.ingredient.repository.IngredientRepository;
import com.ssafy.yaksok.product.entity.Product;
import com.ssafy.yaksok.product.entity.ProductIngredient;
import com.ssafy.yaksok.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 제품 찾기: 우리 DB → 식약처 실시간 조회 → 인터넷 검색 (믿을 수 있는 것부터).
 * 식약처·인터넷에서 찾은 제품은 출처(source)를 붙여 제품 DB에 저장해, 다음 사람은 바로 쓴다.
 * 인터넷 정보는 90일이 지나면 다시 찾는다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductLookupService {

    public static final String WEB_NOTICE = "식약처 정보에 없어서 인터넷으로 검색한 정보입니다.";
    public static final String MFDS_NOTICE = "식약처 데이터에서 바로 찾은 정보예요.";

    public record LookupResponse(String source, String notice, List<CandidateInfo> products) {}

    private final ProductRepository productRepository;
    private final IngredientRepository ingredientRepository;
    private final FoodSafetyClient foodSafety;
    private final WebProductSearcher webSearcher;
    private final OcrAnalysisService ocrAnalysisService;
    private final TransactionTemplate tx;

    public LookupResponse lookup(Long userId, String rawQuery) {
        String query = rawQuery == null ? "" : rawQuery.replaceAll("\\s+", " ").trim();
        if (query.length() < 2) return new LookupResponse("NONE", null, List.of());

        // 1. 우리 DB (이름 그대로, 또는 이름이 들어간 것)
        List<Product> inDb = new ArrayList<>(productRepository.findByPrdlstNm(query).stream().toList());
        if (inDb.isEmpty()) inDb.addAll(productRepository.findTop5ByPrdlstNmContaining(query));
        inDb.removeIf(p -> p.isFromWeb() && isStale(p));
        if (!inDb.isEmpty()) {
            Product first = inDb.get(0);
            String source = first.isFromWeb() ? "WEB" : "DB";
            return new LookupResponse(source, first.isFromWeb() ? WEB_NOTICE : null, toCandidates(userId, inDb));
        }

        LabelParser parser = parser();

        // 2. 식약처 실시간 조회 (제품명 부분 일치). 브랜드가 붙어 못 찾으면 첫 낱말을 떼고 한 번 더
        if (foodSafety.enabled()) {
            List<FoodSafetyClient.MfdsProduct> rows = new ArrayList<>(foodSafety.searchByName(query));
            // 식약처 제품명에는 브랜드가 없는 경우가 많다: 첫 낱말(브랜드)을 떼고도 찾되, 그 브랜드가 제품명이나 제조사에 있어야 한다
            String brand = query.contains(" ") ? query.substring(0, query.indexOf(' ')) : null;
            if (rows.isEmpty() && brand != null) rows.addAll(foodSafety.searchByName(query.substring(brand.length() + 1)));
            FoodSafetyClient.MfdsProduct best = rows.stream().filter(r -> sameProduct(query, brand, r))
                    .max(Comparator.comparingDouble(r -> WebProductSearcher.NameMatch.score(query, r.name()))).orElse(null);
            if (best != null) {
                Product saved = saveMfds(best, parser);
                log.info("식약처에서 찾음: {} (성분 {}개)", saved.getPrdlstNm(), saved.getProductIngredients().size());
                return new LookupResponse("MFDS_API", MFDS_NOTICE, toCandidates(userId, List.of(saved)));
            }
        }

        // 3. 인터넷 검색
        if (webSearcher.enabled()) {
            WebProductSearcher.Finding f = webSearcher.find(query, parser);
            if (f != null) {
                Product saved = saveWeb(query, f);
                log.info("인터넷에서 찾음: {} (성분 {}개, 신뢰 {})", saved.getPrdlstNm(), f.items().size(), f.confidence());
                return new LookupResponse("WEB", WEB_NOTICE, toCandidates(userId, List.of(saved)));
            }
        }
        return new LookupResponse("NONE", null, List.of());
    }

    private Product saveMfds(FoodSafetyClient.MfdsProduct r, LabelParser parser) {
        return tx.execute(s -> productRepository.findFirstByReportNo(r.reportNo()).orElseGet(() -> {
            Product p = productRepository.save(Product.found(r.name(), r.function(), r.intakeMethod(), r.caution(),
                    r.reportNo(), r.manufacturer(), "MFDS_API", null));
            StdrParser.Result std = StdrParser.parse(r.standard(), r.intakeMethod());
            addIngredients(p, parser.parse(std.lines()).items(), BigDecimal.valueOf(std.dailyFactor()));
            return p;
        }));
    }

    private Product saveWeb(String query, WebProductSearcher.Finding f) {
        return tx.execute(s -> {
            String name = query.length() > 100 ? query.substring(0, 100) : query;
            Product p = productRepository.save(Product.found(name, null,
                    "인터넷 상품 정보 기준 (" + ("high".equals(f.confidence()) ? "두 곳 이상 같은 값" : "한 곳") + ")",
                    null, null, null, "WEB", f.url()));
            addIngredients(p, f.items(), BigDecimal.ONE);
            return p;
        });
    }

    private void addIngredients(Product p, List<LabelParser.Item> items, BigDecimal factor) {
        Map<Long, Ingredient> dict = ingredientRepository.findAllById(items.stream().map(LabelParser.Item::ingredientId).toList())
                .stream().collect(Collectors.toMap(Ingredient::getId, Function.identity()));
        for (LabelParser.Item it : items) {
            Ingredient ing = dict.get(it.ingredientId());
            if (ing == null) continue;
            ProductIngredient pi = ProductIngredient.builder().product(p).ingredient(ing)
                    .ingredientAmount(it.amount().multiply(factor)).amountUnit(ing.getDisplayUnit()).build();
            p.getProductIngredients().add(pi);
        }
        productRepository.save(p);
    }

    private List<CandidateInfo> toCandidates(Long userId, List<Product> products) {
        return tx.execute(s -> products.stream().map(p -> {
            Product fresh = productRepository.findById(p.getId()).orElse(p);
            return CandidateInfo.builder()
                    .productId(fresh.getId()).name(fresh.getPrdlstNm()).score(1.0)
                    .ingredients(ocrAnalysisService.ingredientsOf(userId, fresh))
                    .intakeMethod(fresh.getNtkMthd())
                    .source(fresh.getSource()).sourceUrl(fresh.getSourceUrl()).manufacturer(fresh.getManufacturer())
                    .build();
        }).toList());
    }

    private LabelParser parser() {
        return new LabelParser(ingredientRepository.findAll().stream()
                .map(i -> new LabelParser.Entry(i.getId(), i.getIngredientName(), i.getDisplayUnit())).toList());
    }

    /**
     * 같은 제품으로 볼 조건 (틀린 제품을 고르는 것보다 못 찾는 편이 낫다):
     * 제품명 숫자(함량 등)가 같고, 이름 글자가 80% 이상 겹치거나, 브랜드를 뗀 이름이 80% 이상 겹치면서 브랜드가 제품명·제조사에 있다
     */
    static boolean sameProduct(String query, String brand, FoodSafetyClient.MfdsProduct r) {
        if (!WebProductSearcher.NameMatch.numbersAgree(query, r.name())) return false;
        if (WebProductSearcher.NameMatch.score(query, r.name()) >= 0.8) return true;
        if (brand == null) return false;
        String rest = query.substring(brand.length()).trim();
        boolean brandOk = WebProductSearcher.NameMatch.score(brand, r.name() + " " + r.manufacturer()) >= 0.99;
        return brandOk && WebProductSearcher.NameMatch.score(rest, r.name()) >= 0.8;
    }

    private static boolean isStale(Product p) {
        return p.getFetchedAt() != null && p.getFetchedAt().isBefore(LocalDateTime.now().minusDays(90));
    }
}
