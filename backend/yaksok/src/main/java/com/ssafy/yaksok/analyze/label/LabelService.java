package com.ssafy.yaksok.analyze.label;

import com.ssafy.yaksok.analyze.client.AiServerClient;
import com.ssafy.yaksok.analyze.dto.LabelOcrResult;
import com.ssafy.yaksok.analyze.dto.LabelParseResponse;
import com.ssafy.yaksok.ingredient.entity.Ingredient;
import com.ssafy.yaksok.ingredient.repository.IngredientRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 기능: 개인 등록(성분표)
 * 하는 일: 성분표 사진을 AI 서버로 읽고 성분 사전으로 해석한다. 저장하지 않는다.
 * 연결: AnalyzeController /label, AiServerClient, LabelParser
 *
 * DB에 없는 제품: 성분표 사진 → AI 서버 OCR → 성분 사전으로 해석.
 * 저장하지 않는다. 사용자가 확인한 값만 등록 요청으로 들어온다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LabelService {

    private final AiServerClient aiServerClient;
    private final IngredientRepository ingredientRepository;

    /** 성분표 사진 한 장을 읽어 성분 후보와 넣지 않은 줄을 돌려준다 */
    @Transactional(readOnly = true)
    public LabelParseResponse read(byte[] image) {
        LabelOcrResult ocr = aiServerClient.readLabel(image);
        List<String> lines = ocr == null ? List.of()
                : ocr.getLines().stream().map(LabelOcrResult.Line::getText).toList();

        // 성분 사전은 365개라 요청마다 읽어도 가볍다. 성분이 추가되면 바로 반영된다
        List<Ingredient> all = ingredientRepository.findAll();
        Map<Long, Ingredient> byId = all.stream().collect(Collectors.toMap(Ingredient::getId, Function.identity()));
        LabelParser parser = new LabelParser(all.stream()
                .map(i -> new LabelParser.Entry(i.getId(), i.getIngredientName(), i.getDisplayUnit())).toList());
        LabelParser.Result r = parser.parse(lines);

        log.info("성분표 해석: 줄 {}, 성분 {}, 사전에 없음 {}", lines.size(), r.items().size(), r.unmatched().size());
        return new LabelParseResponse(
                r.items().stream().map(i -> {
                    BigDecimal max = byId.get(i.ingredientId()).getMaxIntakeValue();
                    return new LabelParseResponse.Item(i.ingredientId(), i.name(), i.amount(), i.unit(),
                            i.line(), i.labelAmount(), i.labelUnit(), max);
                }).toList(),
                r.unmatched(), lines);
    }
}
