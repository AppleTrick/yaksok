package com.ssafy.yaksok.analyze.label;

import com.ssafy.yaksok.ingredient.util.IngredientNameNormalizer;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 기능: 개인 등록(성분표), DB에 없는 제품 찾기
 * 하는 일: 성분표 한 줄('비타민C 1,000mg')을 성분 사전에 맞춰 성분·함량·단위로 바꾼다. LLM을 쓰지 않는다.
 * 연결: LabelService, StdrParser 결과, WebProductSearcher가 쓴다. 별칭은 IngredientNameNormalizer
 * 주의: IU 환산표가 여기와 global/common/unit/IUConverter 두 곳에 있다 (FEATURES.md 문제 목록)
 *
 * 성분표(영양·기능정보) 한 줄씩을 성분 사전에 맞춰 "성분, 함량, 단위"로 바꾼다.
 *
 * <p>LLM을 쓰지 않는다. 라벨에 적힌 숫자만 쓰고, 사전에 없는 이름은 추측하지 않고 따로 돌려준다.
 * 예: "비타민C 1,000mg (1,000%)" → 비타민 C, 1000, mg
 */
public class LabelParser {

    /** 사전 한 항목: DB 성분 id, 이름, 기준 단위 */
    public record Entry(Long id, String name, String unit) {}

    /** 해석 결과 한 줄 */
    public record Item(Long ingredientId, String name, BigDecimal amount, String unit, String line,
                       BigDecimal labelAmount, String labelUnit) {}

    public record Result(List<Item> items, List<String> unmatched) {}

    // 숫자 + 단위. 단위 뒤에 붙는 α-TE, NE, RAE, DFE 같은 표기는 함께 먹는다
    private static final Pattern AMOUNT = Pattern.compile(
            "([0-9][0-9,]*(?:\\.[0-9]+)?)\\s*(억\\s*CFU|CFU|cfu|mg|㎎|MG|g|㎍|μg|µg|ug|mcg|IU|iu|ml|mL|㎖)(?:\\s*(?:α-TE|a-TE|NE|RAE|DFE|DE))?");

    // 성분이 아니라 표의 안내 줄 (총 내용량, 1일 섭취량, 기준치 비율)
    private static final Pattern NOT_INGREDIENT = Pattern.compile("내용량|섭취량|기준치|열량|1회|1포|1정당");

    // IU → 기준 단위 (식약처 환산)
    private static final Map<String, BigDecimal[]> IU = Map.of(
            "비타민 A", new BigDecimal[]{new BigDecimal("0.3")},      // μg
            "비타민 D", new BigDecimal[]{new BigDecimal("0.025")},    // μg
            "비타민 E", new BigDecimal[]{new BigDecimal("0.67")});    // mg

    private final Map<String, Entry> byKey = new HashMap<>();
    private final List<String> keysLongestFirst;

    /** 성분 사전과 기존 별칭 표로 찾기 키를 만든다 (긴 키부터) */
    public LabelParser(List<Entry> dictionary) {
        Map<String, Entry> byName = new HashMap<>();
        for (Entry e : dictionary) {
            byName.put(e.name(), e);
            byKey.put(IngredientNameNormalizer.normalizeForLookup(e.name()), e);
        }
        // 기존 별칭 표(티아민 → 비타민 B1 등) 중 사전에 있는 성분만
        IngredientNameNormalizer.aliases().forEach((key, standard) -> {
            Entry e = byName.get(standard);
            if (e != null && !key.isEmpty()) byKey.putIfAbsent(key, e);
        });
        keysLongestFirst = byKey.keySet().stream().sorted(Comparator.comparingInt(String::length).reversed()).toList();
    }

    /** 줄마다 숫자와 단위를 찾고 그 앞을 성분 이름으로 맞춘다. 사전에 없으면 따로 모은다 */
    public Result parse(List<String> lines) {
        Map<Long, Item> items = new LinkedHashMap<>();
        List<String> unmatched = new ArrayList<>();
        for (String raw : lines) {
            if (raw == null) continue;
            String line = raw.trim();
            Matcher m = AMOUNT.matcher(line);
            if (!m.find()) continue;                    // 숫자+단위가 없는 줄(제목, 섭취 방법 등)은 건너뛴다
            String namePart = line.substring(0, m.start());
            Entry e = find(namePart);
            if (e == null) {
                String key = IngredientNameNormalizer.normalizeForLookup(namePart);
                if (!key.isEmpty() && !NOT_INGREDIENT.matcher(line).find()) unmatched.add(line);
                continue;
            }
            BigDecimal labelAmount = new BigDecimal(m.group(1).replace(",", ""));
            String labelUnit = unit(m.group(2));
            if (labelUnit.equals("억CFU")) {
                labelAmount = labelAmount.multiply(new BigDecimal("100000000"));
                labelUnit = "CFU";
            }
            BigDecimal amount = convert(e, labelAmount, labelUnit);
            if (amount == null) {                       // 단위를 바꿀 수 없으면 라벨 값 그대로 두고 사람이 고치게 한다
                unmatched.add(line);
                continue;
            }
            items.putIfAbsent(e.id(), new Item(e.id(), e.name(), amount, e.unit(), line, labelAmount, labelUnit));
        }
        return new Result(new ArrayList<>(items.values()), unmatched);
    }

    /** 이름 부분과 정확히 같은 키, 없으면 앞부분이 맞는 가장 긴 키(3글자 이상). 짧은 별칭("인", "b1")이 다른 낱말 속에서 걸리지 않게 한다 */
    Entry find(String namePart) {
        String key = IngredientNameNormalizer.normalizeForLookup(namePart);
        if (key.isEmpty()) return null;
        Entry exact = byKey.get(key);
        if (exact != null) return exact;
        for (String k : keysLongestFirst) {
            if (k.length() >= 3 && key.startsWith(k)) return byKey.get(k);
        }
        return null;
    }

    /** 단위 표기를 하나로 맞춘다 (㎎ → mg, ㎍·mcg → μg) */
    private static String unit(String u) {
        String s = u.replaceAll("\\s+", "");
        return switch (s) {
            case "㎎", "MG" -> "mg";
            case "㎍", "µg", "ug", "mcg" -> "μg";
            case "iu" -> "IU";
            case "cfu" -> "CFU";
            case "mL", "㎖" -> "ml";
            default -> s;
        };
    }

    /** 라벨 단위를 성분의 기준 단위로 바꾼다 (g·mg·μg, 비타민 A·D·E의 IU) */
    private static BigDecimal convert(Entry e, BigDecimal value, String from) {
        String to = e.unit();
        if (to == null || to.equals(from)) return value;
        if (from.equals("IU") && IU.containsKey(e.name())) {
            BigDecimal v = value.multiply(IU.get(e.name())[0]);
            String base = e.name().equals("비타민 E") ? "mg" : "μg";
            return convert(new Entry(e.id(), e.name(), to), v, base);
        }
        BigDecimal f = factor(from), t = factor(to);
        if (f == null || t == null) return null;
        return value.multiply(f).divide(t, 6, RoundingMode.HALF_UP).stripTrailingZeros();
    }

    /** μg 기준 배수 */
    private static BigDecimal factor(String unit) {
        return switch (unit) {
            case "g" -> new BigDecimal("1000000");
            case "mg" -> new BigDecimal("1000");
            case "μg" -> BigDecimal.ONE;
            default -> null;
        };
    }
}
