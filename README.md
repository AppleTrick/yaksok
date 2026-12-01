# 약속 (Yak-Sok)

> 영양제 병을 찍으면 어떤 제품인지 찾아 성분을 보여 주고, 지금 먹는 것과 합쳐 하루 상한을 넘는지 알려 주고, 먹을 시간에 알려 주는 앱

🔗 **써 보기**: https://yaksok.changhee.dev

![약속 화면: 홈, 스캔 결과, 리포트, 알림, 내 영양제](./docs/assets/screens.png)

## 무엇을 하나요

| 기능 | 내용 |
|---|---|
| 찍어서 찾기 | 사진에서 영양제 병·상자를 찾고(YOLO), 라벨 글자를 읽어(OCR), 식약처 제품 목록에서 이름을 찾는다. 확실하지 않으면 사람이 고른다 |
| 안전 확인 | 지금 먹는 영양제와 합친 성분량을 두 기준으로 본다: 식약처 고시 일일섭취량 범위를 넘으면 **주의**, 한국인 영양소 섭취기준 상한섭취량(성별·나이별)을 넘으면 **위험** |
| 모르는 제품 | 우리 DB에 없으면 식약처 실시간 조회, 그래도 없으면 인터넷에서 찾아 "식약처 정보에 없어서 인터넷으로 검색한 정보입니다"로 표기한다 ([설계·구현](./docs/plan/WEB_PRODUCT_SEARCH_PLAN.md)). 원하는 사람은 성분표 사진으로 직접 등록할 수도 있다 |
| 제때 알림 | 먹을 시간에 앱 안에서 알린다(SSE). 안 먹으면 10분 간격으로 세 번까지. 푸시(FCM)는 구현돼 있고 지금 운영에서는 꺼 두었다 |

## 지금 상태 (2026-11-29)

SSAFY 프로젝트(2026-01~02)와 운영 대응(~06)을 거쳐 2026-11부터 다시 고치고 있다. 아래는 모두 **운영에 올라간 것**이다.

| 부분 | 운영 |
|---|---|
| AI 분석 | 외부 API 없는 **YOLO(ONNX) + RapidOCR + 제품명 맞추기** (`/ai/v1/analyze3`, 2026-11-29 전환. 그 전은 Google Vision + Gemini) |
| 개인 등록 | 성분표 사진 → 줄 단위 OCR → 성분 사전으로 해석 → 사람이 확인 → 내 제품에만 저장 → 과다 섭취 계산에 포함 ([리포트](./docs/report/UNKNOWN_PRODUCT_REPORT.md)) |
| 화면 | Astryx 디자인 시스템 + 방향 A(따뜻한 루틴 + AI 신호) |
| 알림 | 시각·요일·방해금지, 10분 간격 최대 3회 (앱을 연 동안 SSE) |
| 제품 DB | 식약처 데이터 **제품 39,794개, 제품별 성분 124,089행** (성분 적재율 52% → 84.8%) |

다음 (설계 완료, 구현 전):
- 성분 이름 통일 (영어 ↔ 한글, 화학 형태·단위 환산) — 지금 별칭 표 77개 중 54개가 DB 성분과 이름이 달라 연결되지 않는 문제부터 ([설계](./docs/plan/INGREDIENT_NORMALIZATION_PLAN.md))
- 품목제조번호로 제품 구분 ([DB 재구축 계획](./docs/plan/DB_REBUILD_PLAN.md)), 병 찾기 가볍게, 서비스 전체 부하 시나리오

![DB에 없는 제품 찾기: 식약처에서 찾은 결과, 인터넷에서 찾은 결과, 리포트](./docs/assets/lookup-flow.png)

우리 DB에 없으면 식약처에 바로 묻고, 그래도 없으면 인터넷에서 찾는다. 인터넷 정보에는 경고와 출처가 붙는다 ([리포트](./docs/report/PRODUCT_LOOKUP_REPORT.md)).

## 숫자로 본 개선

**1. 사진 분석 엔진** — 같은 PC(Ryzen 5 7640HS)에서 AI 서버만, 직접 만든 부하 스크립트로 잰 값

| 항목 | 프로젝트 당시 (YOLO PyTorch + PaddleOCR) | 지금 (ONNX + RapidOCR) |
|---|---|---|
| 사진 한 장, 혼자 쓸 때 p50 | 10.5초 | **1.6초** |
| 동시 4명 p95 | 53.1초 | 3.9초 |
| 메모리 | 2.6~2.8GB | 1.8GB 이하 |
| 몰릴 때 | 메모리가 계속 늘어남 (32명에서 9.8GB) | 정해진 수를 넘으면 503 + 다시 시도 시각 |
| 이미지 | 12.1GB | 1.17GB |

**2. 운영 서버에서 k6로** — ARM 2코어, 컨테이너 28개가 함께 도는 서버. 같은 사진, 같은 조건 ([부하 리포트 5·6절](./docs/report/LOAD_TEST_REPORT.md))

| 항목 | 옛 경로 (Vision + Gemini) | 새 경로 (ONNX, 지금 운영) |
|---|---|---|
| 앱 전체 (백엔드 포함), 1명 | 7.3~11.9초 (앱에서 잼) | **5.4초** (p95 5.8초) |
| AI 서버만, 1명 중앙값 | 2.5초 (무거운 일을 Google이 함) | 5.1초 (서버가 직접 함) |
| 같은 49장에서 찾은 상자 | 14개 | **38개** |
| 외부 유료 API·키 | 필요 | 없음 |
| 이 서버의 한계 | — | 동시 분석 2명까지 p95 10초 안, 4명부터 일부 503 |

AI 서버만 보면 옛 경로가 빠르다. 새 경로로 바꾼 이유는 외부 API 의존과 비용, 요청 중 LLM이 성분을 추측해 저장하던 문제, 몰릴 때 자원을 묶을 수 없던 문제다 ([트러블슈팅 #17](./docs/troubleshooting/017-wrong-speed-comparison.md)).

정확도는 아직 자랑할 수준이 아니다. 이름이 보이는 실제 사진 18장 중 **정답 8, 판별 불가 6, 틀린 후보 4**다. 자세한 내용: [AI 분석 리포트](./docs/report/AI_ONNX_REPORT.md)

## 쓴 데이터

| 데이터 | 출처 | 쓰는 곳 |
|---|---|---|
| 건강기능식품 제품 (제품명, 기능성, 섭취 방법, 주의 사항, 원료·함량 기준) | 식품의약품안전처 **식품안전나라 공공데이터** 건강기능식품 품목제조신고 (칸 이름 `PRDLST_NM`, `PRIMARY_FNCLTY`, `NTK_MTHD`, `IFTKN_ATNT_MATR_CN`, `STDR_STND`) | 제품 DB 39,794개, AI 서버의 이름 목록 39,805개 |
| 성분 사전 (365개, 일일섭취량 범위, 기준 단위) | 식품안전나라 **건강기능식품 기능성 원료(고시형) I2710** (555개). 2026-11-29 운영 DB 값을 이 데이터로 통일 | 성분 맞추기, **주의** 판정 (범위를 넘음) |
| 상한섭취량 (성인, 성별·나이별) | 보건복지부 **2025 한국인 영양소 섭취기준** 요약표 (2025-12-31) — 17개 영양소 23행 | **위험** 판정 (몸에 해로울 수 있는 양) |
| 개별인정형 원료 (787개) | 식품안전나라 I-0040 | 기능성 원료 이름 맞추기 (예정) |
| 질환 목록 (55개) | 프로젝트 기간에 만든 `disease.csv` | 내 정보의 질환 선택 |
| 병·상자 사진 (YOLO 학습) | 공개 이미지 수집 + 자동 라벨링 + 사람 검수 ([데이터 파이프라인](./DataPipeLine/PROJECT_REPORT.md)) | 병 찾기 모델 (mAP@50 0.814) |

제품 데이터를 넣을 때의 문제와 해결: 예전 적재 코드가 통째로 주석 처리돼 운영 제품이 1개였다. 성분 이름의 공백·기호를 맞추고 동의어를 넣어 성분 적재율을 52% → 84.8%로 올렸다. 다만 데이터에 품목제조번호가 없어 **이름이 같은 다른 회사 제품 4,060행이 하나로 합쳐져 있다** ([DB 재구축 계획](./docs/plan/DB_REBUILD_PLAN.md)).

## DB 구조

![약속 DB 구조 (ERD)](./docs/assets/erd.png)

- 공용: 제품(`product`) — 제품별 성분(`product_ingredient`) — 성분 사전(`ingredient`)
- 사용자별: 내 영양제(`user_product`)가 가운데. 복용 알림, 알림 기록, 날짜별 복용, 그리고 DB에 없는 제품의 성분(`user_product_ingredient`, 사람이 확인한 값)
- 회색: 운영에서 꺼 둔 푸시 토큰, 코드에 아직 연결하지 않은 날짜별 복용 기록

## 문제와 해결 (골라서)

| 문제 | 해결 |
|---|---|
| PaddleOCR가 ARM 서버에서 세그폴트 | 원인 추적 후 ONNX + RapidOCR로 다시 만듦 ([#1](./docs/troubleshooting/001-arm-paddleocr-segfault.md), [#9](./docs/troubleshooting/009-yolo-paddle-dll-subprocess.md)) |
| 알림이 두 번 울리거나 끝없이 다시 감, 밤에 만든 아침 알림이 안 옴 | 묶음 발송·실제 발송만 기록·날짜 있는 상태 ([알림 리포트](./docs/report/NOTIFICATION_REPORT.md)) |
| 다른 사람의 과다 섭취 정보를 볼 수 있던 API | 로그인한 사람 기준으로 고정 (#12) |
| 운영 제품 DB가 1개 | 적재 다시 만들기, 적재율 52% → 84.8% |
| "새 경로가 빠르다"는 단위가 다른 비교 | k6로 같은 조건에서 다시 재고 고쳐 적음 ([#17](./docs/troubleshooting/017-wrong-speed-comparison.md)) |
| 서비스 하나 바꾸다 공유 MySQL이 2~3분 내려감 | compose 버전 차이 원인 확인, `--no-deps`·`--dry-run` 규칙 ([#18](./docs/troubleshooting/018-compose-recreated-mysql.md)) |
| 모르는 제품이 과다 섭취 계산에서 빠지거나, LLM이 추측해 저장 | 성분표 + 사람 확인 ([#19](./docs/troubleshooting/019-unknown-product-missing-in-overdose.md)) |
| "상한"이 두 기준으로 섞여 있었다 | 주의(식약처 범위)와 위험(2025 섭취기준 상한)으로 나눔 ([#20](./docs/troubleshooting/020-upper-limit-mixed-standards.md)) |
| 제품 성분 22%의 단위가 달라 잘못 더해짐 | 단위를 맞추고 못 맞추는 줄은 계산에서 뺌 ([#21](./docs/troubleshooting/021-ingredient-unit-mismatch.md)) |
| 하루 3번 먹는 제품을 1번 양으로 셈 | 144개를 하루 양으로 고치고 기준을 화면에 표시 ([#22](./docs/troubleshooting/022-per-serving-vs-daily.md)) |
| 다른 회사 제품을 같은 제품으로 고름 | 숫자·브랜드까지 맞아야 같은 제품 ([#23](./docs/troubleshooting/023-wrong-product-match.md)) |

전체: [트러블슈팅](./docs/troubleshooting/README.md) — 문제마다 파일 하나, 목록 표로 먼저 보여 준다

## 구조

```
사용자 (PWA)
  │ HTTPS
Cloudflare → Traefik (ARM 서버, Docker Compose)
  ├─ yaksok-front    Next.js 16 · React 19 · Astryx
  ├─ yaksok-back     Spring Boot 3.5 · Java 17 · MySQL · 토큰 버킷 · 서킷 브레이커
  └─ yaksok-fastapi  AI 서버: 병 찾기(YOLO ONNX) · 글자 읽기(RapidOCR) · 성분표 읽기, 입장 제한
배포: master에 머지하면 Jenkins가 바로 빌드·배포
```

자세한 흐름: [시스템 아키텍처](./docs/ARCHITECTURE.md)

## 기술 스택

| 영역 | 기술 |
|---|---|
| 프론트 | Next.js 16 (App Router) · React 19 · TypeScript · [Astryx](https://github.com/meta/astryx) · Framer Motion · PWA |
| 백엔드 | Spring Boot 3.5 · Java 17 · JPA · MySQL · Spring Security(JWT) · SSE · Resilience4j · ShedLock |
| AI 서버 | FastAPI · YOLO11 · ONNX Runtime · RapidOCR(PP-OCRv5 한국어) / 옛 경로: Google Vision · Gemini · PaddleOCR |
| 데이터 | Ultralytics · Albumentations · OpenCV · 직접 만든 라벨 검수 도구 |
| 인프라 | Docker · Jenkins · Traefik · Cloudflare |

## 문서

| 문서 | 내용 |
|---|---|
| [시스템 아키텍처](./docs/ARCHITECTURE.md) | 구성, 분석·알림·인증 흐름, 배포 |
| [개발 여정](./docs/DEVELOPMENT_HISTORY.md) | 프로젝트 기간부터 이후 개선까지, 왜 그렇게 했는지 |
| [트러블슈팅](./docs/troubleshooting/README.md) | 문제별 증상 → 원인 → 수정 |
| [기능 지도](./docs/FEATURES.md) | 기능별 요구사항과 상태, 흐름, 코드에 박힌 값, 알려진 문제, 파일·함수별 설명 |
| **보고서** | |
| [AI 분석: 외부 API 없이](./docs/report/AI_ONNX_REPORT.md) | ONNX + RapidOCR로 바꾼 이유, 방식, 정확도, 한계 (2026-11) |
| [부하 시험과 임계점](./docs/report/LOAD_TEST_REPORT.md) | k6로 운영 서버에서 잰 한계, 토큰 버킷·입장 제한·서킷 브레이커 (2026-11) |
| [DB에 없는 제품 찾기](./docs/report/PRODUCT_LOOKUP_REPORT.md) | 우리 DB → 식약처 실시간 조회 → 인터넷 검색. 틀린 값을 넣지 않는 방법과 한계 (2026-11) |
| [개인 등록 (성분표)](./docs/report/UNKNOWN_PRODUCT_REPORT.md) | 성분표 사진 → 사람 확인 → 내 제품에만 저장. 추측하지 않는 원칙 (2026-11) |
| [알림 시스템](./docs/report/NOTIFICATION_REPORT.md) | SSE/FCM 라우팅, 묶음 발송, 알림이 안 오던 원인 12가지 |
| [디자인 개선](./docs/report/DESIGN_REPORT.md) | 로딩 깜빡임, 휴대폰 크기 대응, Astryx, 방향 A (2026-11) |
| [OCR: PaddleOCR → Google Vision](./docs/report/OCR_PIPELINE_TECHNICAL_REPORT.md) | 프로젝트 당시의 전환과 ARM 세그폴트 분석 (2026-06 기록) |
| [데이터 파이프라인](./DataPipeLine/PROJECT_REPORT.md) | YOLO 모델 V1 → V3 (mAP@50 0.814) |
| **계획** | |
| [인터넷 제품 검색](./docs/plan/WEB_PRODUCT_SEARCH_PLAN.md) | 식약처에 없는 제품을 인터넷에서 찾는 흐름, 검증, 표기 |
| [성분 이름 통일](./docs/plan/INGREDIENT_NORMALIZATION_PLAN.md) | 영어 ↔ 한글, 화학 형태, 단위 환산, 맞추기 순서 |
| [DB 재구축 계획](./docs/plan/DB_REBUILD_PLAN.md) | 성분 적재율 52% → 80% 이상, 제품 구분 키 |
| **운영** | |
| [배포 설정](./deploy/README.md) | 운영 서버의 약속 compose와 변수 이름. 서버를 바꾸는 순서 |
| **작업 규칙** | |
| [CLAUDE.md](./CLAUDE.md), [디자인 문서](./frontend/DESIGN.md) | 화면 작업 규칙, 디자인 토큰, 검사 방법 |
| [작업 기록](./docs/history/) | 날짜별 작업 내역 |

## 시작하기

```bash
# 프론트 (http://localhost:3000)
cd frontend && npm ci && npm run dev

# 백엔드 (MySQL, JWT_SECRET 등 환경변수 필요: backend/yaksok/README.md)
cd backend/yaksok && ./gradlew bootRun

# AI 서버 (운영과 같은 새 경로, 외부 API 없음, 모델 파일 필요: fastapi/README.md)
cd fastapi && pip install -r requirements-onnx.txt && uvicorn app.main_onnx:app --port 8000

# AI 서버 — 옛 경로 (Google Vision 키 필요, 운영에서 내림)
cd fastapi && pip install -r requirements.txt && uvicorn app.main:app --port 8000
```

## 팀

팀장 박창희 · 팀원 하윤철, 박종현, 이유정, 허승, 김태희 (SSAFY 2026-01~02). 2026-11 이후 개선은 박창희.
