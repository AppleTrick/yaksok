# 백엔드 변경 이력

백엔드(`backend/yaksok`), AI 서버(`fastapi`), DB 구조와 데이터를 다룬다. 양식과 쓰는 법은 [README](./README.md)에 있다. 최신 항목이 위다.

## 2026-12-07 · 내 영양제 아이콘 저장 (PR #38)

- 무엇을: `user_product`에 `icon` 칸을 더하고, 아이콘을 바꾸는 `PATCH /api/v1/products/user/{id}/icon`을 만들었다. 오늘 먹을 목록(`GET /api/v1/intakes/today`)에 `icon`이 함께 나간다.
- 왜: 사용자가 고른 아이콘 모양을 다른 기기와 다음 접속에서도 그대로 보여 주려고.
- 어디서: `SupplementIcon`(새 enum), `UserProduct`, `UserProductService.changeIcon`, `ProductController`, `IntakeResponse`, `IntakeService`
- 확인: 새 시험 `UserProductIconTest` 3개 통과(본인 것만, 정해진 모양만). 전체 68개 중 17개 실패는 전부터 같은 17개
- 관련: [프론트 같은 날 항목](./frontend.md). 칸은 비어도 되고 JPA가 배포 때 만든다
- 남은 것: 없음

## 2026-11-30 · Groq API 키 글자를 로그에 남기지 않음 (PR #32)

- 무엇을: 시작 로그에 키 대신 "API Key 로드됨 (길이 N자)"만 남긴다.
- 왜: 키 앞 5글자와 뒤 3글자를 로그에 찍고 있었다.
- 어디서: `global/llm/service/GroqLLMServiceImpl.java`
- 확인: 배포 뒤 운영 로그에 "API Key 로드됨 (길이 56자)"
- 관련: [보안 같은 날 항목](./security.md)
- 남은 것: 없음

## 2026-11-30 · AI 서버 파일·함수마다 설명 (PR #30)

- 무엇을: 파이썬 파일 18개 맨 위에 설명을, 함수 33개에 한 줄 설명을 달았다. 운영 코드(`main_onnx`, `scan/`)와 예전 코드(`main`, `services/`)를 머리에서 나눴다.
- 왜: 운영 서버와 되돌릴 때만 쓰는 예전 서버가 같은 폴더에 있어 헷갈렸다.
- 어디서: `fastapi/`
- 확인: `pytest` 10개 통과, `pyflakes` 경고 0, 배포 뒤 `/ready`
- 관련: [기능 지도](../FEATURES.md)
- 남은 것: 메트릭과 트레이싱이 운영 서버에 붙어 있지 않다 ([TODO](../TODO.md))

## 2026-11-30 · 백엔드 파일·메서드마다 설명 주석 (PR #28)

- 무엇을: 파일 194개(시험 포함) 맨 위에 설명을, 메서드 378개에 한 줄 설명을 달았다. 안 쓰는 import 19개와 오타 두 개를 고쳤다.
- 왜: 어떤 파일이 어느 기능을 맡는지, 코드에 박힌 값과 안 쓰는 코드가 어디 있는지 알기 어려웠다.
- 어디서: `backend/yaksok/src`
- 확인: `./gradlew test` 65개 중 17개 실패 (전부터 같은 17개), 배포 뒤 시작 로그
- 관련: [기능 지도](../FEATURES.md)
- 남은 것: 안 쓰는 클래스와 통째로 주석 처리된 파일 정리 ([TODO](../TODO.md))

## 2026-11-29 · DB에 없는 제품을 식약처와 인터넷에서 찾기 (PR #25)

- 무엇을: 우리 DB, 식약처 실시간 조회(C003), NAVER 웹문서 검색 순서로 제품과 성분을 찾아 저장한다.
- 왜: DB에 없는 제품은 사람이 성분표를 입력해야만 했다.
- 어디서: `product/lookup/*`, `POST /api/v1/products/lookup`, `product`에 칸 5개(`report_no`, `manufacturer`, `source`, `source_url`, `fetched_at`)
- 확인: 새 시험 10개 통과, 로컬에서 실제 키로 식약처 1.1초, 인터넷 2.4초
- 관련: [트러블슈팅 023](../troubleshooting/023-wrong-product-match.md), [024](../troubleshooting/024-web-page-bot-check.md), [제품 찾기 리포트](../report/PRODUCT_LOOKUP_REPORT.md)
- 남은 것: 없음

## 2026-11-29 · 1회분 기준 제품을 하루 양으로 (PR #24, 운영 DB)

- 무엇을: 식약처 기준이 한 번 먹는 양인 제품 144개의 성분을 하루 양으로 고쳤다 (2배 109개, 3배 35개). 성분표 등록에서 하루 횟수를 곱하지 않는다.
- 왜: 하루 2~3번 먹는 제품을 1번 양으로 세고 있었다.
- 어디서: 운영 DB에서 직접 (되돌리기 표 `serving_fix_20261129`), `analyze/label`, 분석 응답에 섭취 방법
- 확인: 컴파일, 운영 리포트
- 관련: [트러블슈팅 022](../troubleshooting/022-per-serving-vs-daily.md)
- 남은 것: 섭취 방법 문장이 정해진 꼴이 아닌 약 2만 4천 개 ([TODO](../TODO.md))

## 2026-11-29 · 단위가 다른 성분은 계산에서 뺌 (PR #22, 운영 DB)

- 무엇을: 성분마다 정한 단위로 바꿀 수 있는 줄은 운영 DB에서 바꾸고 못 바꾸는 8,813줄은 과다 섭취 계산에서 뺀다.
- 왜: 제품 성분 124,089줄 중 27,427줄(22%)의 단위가 달라 잘못 더해졌다.
- 어디서: 운영 DB에서 직접 (백업 표 `product_ingredient_unit_bak_20261129`), `OverdoseRepository`
- 확인: `./gradlew test` (전부터 같은 17개 실패), 배포 뒤 API
- 관련: [트러블슈팅 021](../troubleshooting/021-ingredient-unit-mismatch.md)
- 남은 것: 비타민 A의 RE와 RAE를 같은 값으로 봄

## 2026-11-29 · 2025 상한섭취량으로 "위험" 단계 (PR #21, 운영 DB)

- 무엇을: 식약처 범위를 넘으면 주의, 2025 상한섭취량을 넘으면 위험이다. 코드에 박힌 기준표 `NutrientReferenceData`를 지웠다.
- 왜: 2020년판 표에 출처 없는 값이 절반 넘게 섞여 있었고 성분 사전의 상한 칸에는 두 기준이 섞여 있었다.
- 어디서: 새 표 `intake_upper_limit` (성인 17개 영양소를 운영 DB에 직접 넣음), `UpperLimitService`, 성분 사전 27개 값을 I2710으로 맞춤
- 확인: 새 시험 `UpperLimitServiceTest` 3개 통과
- 관련: [트러블슈팅 020](../troubleshooting/020-upper-limit-mixed-standards.md)
- 남은 것: 없음

## 2026-11-29 · 성분표 사진으로 성분까지 등록 (PR #17)

- 무엇을: AI 서버가 성분표를 줄 단위로 읽고(`/ai/v1/ocr`), 백엔드가 성분 사전으로 이름과 양을 맞춘다. 사람이 확인한 값만 그 사용자 제품에 저장한다.
- 왜: 직접 등록한 제품은 성분이 비어 과다 섭취 계산에서 빠졌다. 예전 방식은 LLM이 성분을 추측해 모두가 쓰는 DB에 저장했다.
- 어디서: `analyze/label/*`, 새 표 `user_product_ingredient`, `unknown_product_report`, `fastapi/app/main_onnx.py`
- 확인: 새 `LabelParserTest` 4개, AI 서버 시험 10개
- 관련: [트러블슈팅 019](../troubleshooting/019-unknown-product-missing-in-overdose.md)
- 남은 것: 없음

## 2026-11-29 · 질환 55개와 시험 계정 시연 데이터 (운영 DB)

- 무엇을: 질환 목록 55개와, 시험 계정의 영양제·알림·방해금지·복용 기록을 넣었다.
- 왜: 질환을 고를 수 없었고 시연할 데이터가 없었다.
- 어디서: 운영 DB에서 직접 (git에 넣지 않음)
- 확인: 같은 SQL을 먼저 넣고 되돌려 본 뒤 적용
- 관련: 없음
- 남은 것: 없음

## 2026-11-29 · 식약처 데이터로 제품과 성분 넣기 (PR #14, 운영 DB)

- 무엇을: 운영 DB의 제품이 1개에서 39,794개로, 성분 사전이 8개에서 365개로 늘었다.
- 왜: AI가 이름을 맞혀도 대부분 "DB에 없는 제품"으로 끝났다. 예전 적재 코드는 통째로 주석 처리돼 있었다.
- 어디서: 운영 DB에서 직접. 적재 도구는 PR #18에서 저장소 밖으로 옮겼다
- 확인: 운영과 같은 구조의 로컬 MySQL에서 넣기, 다시 넣기, 되돌리기
- 관련: [DB 재구축 계획](../plan/DB_REBUILD_PLAN.md)
- 남은 것: 이름이 같은 다른 회사 제품 4,060줄이 합쳐져 있다 ([TODO](../TODO.md))

## 2026-11-29 · 빈 Firebase 설정에도 백엔드가 뜸 (PR #12)

- 무엇을: `FIREBASE_CREDENTIALS_PATH`가 비어 있으면 Firebase만 끄고 나머지는 뜬다.
- 왜: Firebase와 카카오를 운영에서 꺼 두기로 했는데 빈 값이면 시작이 멈췄다.
- 어디서: `FirebaseConfig`
- 확인: 배포 뒤 변수를 비우고 백엔드 시작 확인
- 관련: [보안 같은 날 항목](./security.md)
- 남은 것: 없음

## 2026-11-29 · 서비스가 끝난 Groq 모델 바꾸기 (PR #3)

- 무엇을: 기본 모델을 `openai/gpt-oss-120b`, 예비 모델을 `openai/gpt-oss-20b`로 바꿨다.
- 왜: 쓰던 두 모델이 Groq에서 서비스가 끝나 404를 돌려줬다.
- 어디서: `application.yml`, `GroqLLMServiceImpl.java`, 운영 `.env`
- 확인: 서버 키로 새 모델 두 개 모두 200
- 관련: [트러블슈팅 016](../troubleshooting/016-groq-model-404.md)
- 남은 것: 없음

## 2026-11-26 · 외부 API 없는 AI 서버, 알림 고침 (PR #1)

- 무엇을: YOLO(ONNX), RapidOCR, 제품 이름 맞추기로 도는 새 AI 서버를 만들었다. 다음 날 알림이 막히던 것을 고치고 요일과 다시 알리기(10분 간격 3번)를 넣었다.
- 왜: 예전 AI 서버는 Google Vision과 LLM에 기댔고 요청마다 프로세스를 띄워 느렸다. 알림은 날짜 없이 시각만 저장해 밤에 만든 아침 알림이 오지 않았다.
- 어디서: `fastapi/app/main_onnx.py`, `fastapi/app/scan/*`, `notification/*`, `notification`에 칸 4개
- 확인: AI 서버 시험 9개, 백엔드 시험
- 관련: [트러블슈팅 009](../troubleshooting/009-yolo-paddle-dll-subprocess.md), [010](../troubleshooting/010-night-alarm-missing.md), [AI 분석 리포트](../report/AI_ONNX_REPORT.md)
- 남은 것: 없음 (운영 전환은 PR #16)

## 2026-11-26 · 시험 코드를 지금 코드에 맞춤 (PR #2)

- 무엇을: 로그아웃 방식, 메서드 이름, 오류 코드, 가입 값에 맞춰 시험 세 파일을 고쳤다.
- 왜: 코드가 바뀌었는데 시험은 옛 모양이었다.
- 어디서: `AuthControllerTest`, `UserControllerTest`, `UserServiceTest`
- 확인: 운영 작업 폴더와 같은지 `git diff`
- 관련: [인프라 같은 날 항목](./infra.md)
- 남은 것: 스프링 환경을 띄우지 못하는 시험 17개 ([TODO](../TODO.md))

## 2026-06-17 · Gemini 직접 호출, PNG 오류, LLM을 Groq로

- 무엇을: AI 서버의 Gemini 호출을 교육용 프록시에서 공식 API로 바꿨다. PNG(투명 배경)를 올리면 500이 나던 것을 고쳤다. 백엔드 LLM을 OpenAI에서 Groq로 바꿨다.
- 왜: 교육용 프록시 키가 맞지 않았고 백엔드는 키가 비어 성분 분석이 조용히 실패하고 있었다.
- 어디서: `fastapi/app/services/llm_service.py`, `vision_service.py`, `GroqLLMServiceImpl.java`
- 확인: 운영 컨테이너 안에서 `/ai/v1/analyze2` 200, Groq 모델 200
- 관련: [트러블슈팅 005](../troubleshooting/005-llm-silent-failure.md), [006](../troubleshooting/006-png-rgba-500.md), [008](../troubleshooting/008-gms-proxy-to-official-api.md), [그 시점 기록](./archive/20260617.md)
- 남은 것: 없음
