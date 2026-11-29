package com.ssafy.yaksok.product.lookup;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 기능: DB에 없는 제품 찾기
 * 하는 일: 식약처 기준·규격에서 성분 표시량을 뽑고, 섭취 방법으로 하루 양 배수를 계산한다.
 * 연결: ProductLookupService.saveMfds
 * 주의: 배수는 2·3·4배로 딱 떨어질 때만 쓴다
 *
 * 식약처 기준·규격(STDR_STND)과 섭취 방법(NTK_MTHD)을 읽는다.
 *
 * <p>기준·규격 한 줄 예: "4. 칼슘 : 표시량(285.9mg/1500mg)의 80~150%".
 * 성분 이름과 표시량(285.9mg)을 "칼슘 285.9mg" 모양으로 돌려주면, 성분 사전 맞추기와 단위 환산은
 * 성분표 해석기({@code LabelParser})가 맡는다. 표시량 뒤의 "/1500mg"은 그 양이 어느 만큼에 들었는지(기준량)이다.
 *
 * <p>기준량이 하루에 먹는 양과 다르면(예: 1회분 기준인데 하루 3회) 하루 양으로 늘린다.
 * 하루 양을 섭취 방법에서 확실히 계산할 수 있고 배수가 2·3·4배로 떨어질 때만 바꾼다. 아니면 그대로(하루 양으로 본다).
 */
public final class StdrParser {

    private StdrParser() {
    }

    public record Result(List<String> lines, int dailyFactor) {}

    // "칼슘 : 표시량(285.9mg/1500mg)" / "비타민C: 표시량(3,000 mg/ 3,000 mg)"
    private static final Pattern ROW = Pattern.compile(
            "^\\s*(?:\\(?\\d+\\)|\\d+[.)])?\\s*([^:：]+?)\\s*[:：]\\s*표시량\\s*\\(\\s*([0-9][0-9,]*(?:\\.[0-9]+)?)\\s*([a-zA-Zμµ㎍㎎α\\-]+(?:\\s*[a-zA-Z\\-α]+)?)\\s*(?:/\\s*([0-9][0-9,]*(?:\\.[0-9]+)?)\\s*(mg|g|kg))?");

    // 하루 양: "1일 2회, 1회 2정(1,000mg)" / "1일 3회, 1회 1포(3g)" / "1일 1회, 1회 3g"
    private static final Pattern DAILY_WITH_WEIGHT = Pattern.compile(
            "1\\s*일\\s*([0-9]+)\\s*회[^.]*?1\\s*회\\s*[0-9.]+\\s*(?:정|캡슐|포|병|알|스틱|개|ml|mL|g)?\\s*\\(\\s*([0-9][0-9,]*(?:\\.[0-9]+)?)\\s*(mg|g)\\s*\\)");
    private static final Pattern DAILY_PLAIN = Pattern.compile(
            "1\\s*일\\s*([0-9]+)\\s*회[^.]*?1\\s*회\\s*([0-9][0-9,]*(?:\\.[0-9]+)?)\\s*(mg|g)\\b");

    /** 기준·규격 줄을 '칼슘 285.9mg' 꼴로 뽑고 하루 양 배수를 정한다 */
    public static Result parse(String stdr, String ntkMthd) {
        List<String> lines = new ArrayList<>();
        BigDecimal basis = null;
        boolean basisConsistent = true;
        if (stdr != null) {
            for (String raw : stdr.split("\\r?\\n")) {
                Matcher m = ROW.matcher(raw);
                if (!m.find()) continue;
                String name = m.group(1).trim();
                lines.add(name + " " + m.group(2) + m.group(3).replaceAll("\\s+", ""));
                if (m.group(4) != null) {
                    BigDecimal b = mg(m.group(4), m.group(5));
                    if (basis == null) basis = b;
                    else if (b.compareTo(basis) != 0) basisConsistent = false;
                }
            }
        }
        return new Result(lines, basisConsistent ? dailyFactor(basis, ntkMthd) : 1);
    }

    /** 기준량 대비 하루 양의 배수. 확실하지 않으면 1 */
    static int dailyFactor(BigDecimal basisMg, String ntkMthd) {
        if (basisMg == null || basisMg.signum() <= 0 || ntkMthd == null) return 1;
        String m = ntkMthd.replaceAll("\\s+", " ");
        BigDecimal daily = null;
        Matcher a = DAILY_WITH_WEIGHT.matcher(m);
        if (a.find()) {
            daily = mg(a.group(2), a.group(3)).multiply(new BigDecimal(a.group(1)));
        } else {
            Matcher b = DAILY_PLAIN.matcher(m);
            if (b.find()) daily = mg(b.group(2), b.group(3)).multiply(new BigDecimal(b.group(1)));
        }
        if (daily == null) return 1;
        double k = daily.doubleValue() / basisMg.doubleValue();
        for (int n : new int[]{2, 3, 4}) {
            if (Math.abs(k - n) / n < 0.02) return n;
        }
        return 1;
    }

    /** 숫자와 단위를 mg로 바꾼다 */
    private static BigDecimal mg(String number, String unit) {
        BigDecimal v = new BigDecimal(number.replace(",", ""));
        return switch (unit.toLowerCase()) {
            case "g" -> v.multiply(BigDecimal.valueOf(1000));
            case "kg" -> v.multiply(BigDecimal.valueOf(1_000_000));
            default -> v;
        };
    }
}
