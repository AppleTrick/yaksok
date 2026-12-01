# 005. "성분분석이 안 돼요" — 에러 없이 조용히 실패한 LLM 호출

| 항목 | 내용 |
|---|---|
| 날짜 | 2026-06 |
| 분야 | 백엔드 (LLM) |
| 관련 | 없음 |

[목록으로](./README.md)

## 증상

영양제 성분 분석 결과가 항상 빈 값.

## 추적

`OcrAnalysisService.fetchAndSaveProductFromLlm()` → `LLMServiceFacade` → `OpenAILLMServiceImpl` 호출 체인을 따라가니, `.env`의 `OPENAI_API_KEY`가 비어 있어 매번 `RuntimeException("OpenAI API Key 설정 오류")` → 예외를 캐치해 빈 성분 리스트만 반환하고 있었다. **에러 로그도 사용자 오류도 없이 조용히 실패.**

## 원인

`application.yml`의 기본 API URL이 SSAFY GMS 프록시였는데, 팀원이 개인 키(`sk-...`)를 쓰려고 공식 OpenAI URL로 바꾼 상태였다. 즉 개인 OpenAI 키가 필요한데 키가 비어 있었다.

## 해결

LLM을 OpenAI에서 Groq로 교체. `groq/compound` 호출 실패 시 `qwen/qwen3.6-27b`로 자동 폴백. 두 모델 모두 curl로 200 확인 후 배포.

## 교훈

ssadagu·ijip과 동일한 패턴: **폴백이 장애를 숨긴다.** "빈 값 반환"은 안전하지만 기능이 죽은 것을 가린다. 조용한 실패는 반드시 관측(로그/모니터링)되어야 한다.
