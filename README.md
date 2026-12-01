# 약속 (Yak-Sok)

> 영양제 병을 찍으면 어떤 제품인지 찾아 성분을 보여 주고 지금 먹는 것과 합쳐 하루 상한을 넘는지 알려 주고 먹을 시간에 알려 주는 앱

🔗 **써 보기**: https://yaksok.changhee.dev

![약속 화면: 홈, 스캔 결과, 리포트, 알림, 내 영양제](./docs/assets/screens.png)

## 무엇을 하나요

| 기능 | 내용 |
|---|---|
| 찍어서 찾기 | 사진에서 영양제 병·상자를 찾고(YOLO), 라벨 글자를 읽어(OCR), 식약처 제품 목록에서 이름을 찾는다. 확실하지 않으면 사람이 고른다 |
| 안전 확인 | 지금 먹는 영양제와 합친 하루 성분량을 두 기준으로 본다. 식약처 기능성 원료 범위를 넘으면 **주의**, 2025 한국인 영양소 섭취기준 상한섭취량(성별·나이별)을 넘으면 **위험**이다 |
| 모르는 제품 | 우리 DB에 없으면 식약처에 실시간으로 묻고, 그래도 없으면 인터넷에서 찾는다. 인터넷 정보에는 "식약처 정보에 없어서 인터넷으로 검색한 정보입니다"를 붙인다. 원하는 사람은 성분표 사진으로 직접 등록할 수도 있다 |
| 제때 알림 | 먹을 시간에 앱 안에서 알린다(SSE). 안 먹으면 10분 간격으로 세 번까지. 푸시(FCM)는 구현돼 있고 지금 운영에서는 꺼 두었다 |

![DB에 없는 제품 찾기: 식약처에서 찾은 결과, 인터넷에서 찾은 결과, 리포트](./docs/assets/lookup-flow.png)

## 지금 운영 중인 것 (2026-12-01)

SSAFY 팀 프로젝트(2026-01~02)와 운영 대응(~06)을 거쳐, 2026-11부터 혼자 다시 고치고 있다. 아래는 모두 운영에 올라가 있다.

| 부분 | 운영 |
|---|---|
| AI 분석 | 외부 API 없는 YOLO(ONNX) + RapidOCR + 제품명 맞추기 (`/ai/v1/analyze3`, 2026-11-29 전환. 그 전은 Google Vision + Gemini) |
| 모르는 제품 | 우리 DB, 식약처 실시간 조회, 인터넷 검색 순서로 찾기. 성분표 사진으로 직접 등록 |
| 안전 확인 | 하루 양 기준으로 맞춘 성분을 단위까지 맞춰 더하고, 주의와 위험 두 단계로 알림 |
| 화면 | Astryx 디자인 시스템 + 방향 A(따뜻한 루틴 + AI 신호), 접는 폰부터 태블릿까지 |
| 알림 | 시각·요일·방해금지, 10분 간격 최대 3회 (앱을 연 동안 SSE) |
| 제품 DB | 식약처 데이터로 제품 39,794개, 제품별 성분 124,089줄 |

기능마다 지금 어디까지 되는지는 [기능 지도](./docs/FEATURES.md)에 있다.

## 숫자로 본 개선

**1. 사진 분석 엔진**: 같은 PC(Ryzen 5 7640HS)에서 AI 서버만, 직접 만든 부하 스크립트로 잰 값

| 항목 | 프로젝트 당시 (YOLO PyTorch + PaddleOCR) | 지금 (ONNX + RapidOCR) |
|---|---|---|
| 사진 한 장, 혼자 쓸 때 p50 | 10.5초 | **1.6초** |
| 동시 4명 p95 | 53.1초 | 3.9초 |
| 메모리 | 2.6~2.8GB | 1.8GB 이하 |
| 몰릴 때 | 메모리가 계속 늘어남 (32명에서 9.8GB) | 정해진 수를 넘으면 503과 다시 시도할 시각 |
| 이미지 | 12.1GB | 1.17GB |

**2. 운영 서버에서 k6로**: ARM 2코어, 컨테이너 28개가 함께 도는 서버. 같은 사진, 같은 조건 ([부하 리포트 5·6절](./docs/report/LOAD_TEST_REPORT.md))

| 항목 | 옛 방식 (Vision + Gemini) | 새 방식 (ONNX, 지금 운영) |
|---|---|---|
| 앱 전체 (백엔드 포함), 1명 | 7.3~11.9초 (앱에서 잼) | **5.4초** (p95 5.8초) |
| AI 서버만, 1명 중앙값 | 2.5초 (무거운 일을 Google이 함) | 5.1초 (서버가 직접 함) |
| 같은 49장에서 찾은 상자 | 14개 | **38개** |
| 외부 유료 API·키 | 필요 | 없음 |
| 이 서버의 한계 | | 동시 분석 2명까지 p95 10초 안, 4명부터 일부 503 |

AI 서버만 보면 옛 방식이 빠르다. 새 방식으로 바꾼 이유는 외부 API 의존과 비용, 요청 중 LLM이 성분을 추측해 저장하던 문제, 몰릴 때 자원을 묶을 수 없던 문제다 ([트러블슈팅 017](./docs/troubleshooting/017-wrong-speed-comparison.md)).

정확도는 아직 자랑할 수준이 아니다. 이름이 보이는 실제 사진 18장 중 정답 8, 판별 불가 6, 틀린 후보 4다 ([AI 분석 리포트](./docs/report/AI_ONNX_REPORT.md)).

## 해결한 문제

겪은 문제를 하나씩 파일로 남겼다. 표에서 골라 바로 들어가면 증상, 원인, 해결, 교훈이 있다. 전체 목록: [트러블슈팅](./docs/troubleshooting/README.md)

**AI 분석**

| 문제 | 해결 |
|---|---|
| [001](./docs/troubleshooting/001-arm-paddleocr-segfault.md) PaddleOCR가 ARM 서버에서 분석 중에 죽음 | 배포 전에 찾아 막음. 뒤에 ONNX + RapidOCR로 다시 만듦 |
| [002](./docs/troubleshooting/002-yolo-false-positive.md) 데이터를 늘렸더니 컵을 영양제로 봄 | 영양제 없는 배경 사진을 섞어 다시 학습 (mAP@50 0.814) |
| [009](./docs/troubleshooting/009-yolo-paddle-dll-subprocess.md) 사진 한 장에 10초 | 라이브러리 충돌을 피하려 매번 띄우던 프로세스를 없앰. 1.6초 |
| [017](./docs/troubleshooting/017-wrong-speed-comparison.md) "새 방식이 더 빠르다"가 틀린 비교 | k6로 같은 조건에서 다시 잼 |

**데이터와 과다 섭취 판단**

| 문제 | 해결 |
|---|---|
| [019](./docs/troubleshooting/019-unknown-product-missing-in-overdose.md) DB에 없는 제품이 계산에서 빠지거나 LLM이 성분을 추측 | 성분표 사진과 사람 확인 |
| [020](./docs/troubleshooting/020-upper-limit-mixed-standards.md) "상한" 칸에 두 기준이 섞임 | 주의(식약처 범위)와 위험(2025 상한섭취량)으로 나눔 |
| [021](./docs/troubleshooting/021-ingredient-unit-mismatch.md) 제품 성분 22%의 단위가 달라 잘못 더함 | 단위를 맞추고 못 맞추는 줄은 뺌 |
| [022](./docs/troubleshooting/022-per-serving-vs-daily.md) 하루 3번 먹는 제품을 1번 양으로 셈 | 144개를 하루 양으로, 기준을 화면에 표시 |
| [023](./docs/troubleshooting/023-wrong-product-match.md) 다른 회사 제품을 같은 제품으로 고름 | 숫자와 브랜드까지 맞아야 같은 제품 |
| [024](./docs/troubleshooting/024-web-page-bot-check.md) 인터넷에서 제품 페이지를 못 가져옴 | 우회하지 않고 검색 결과 제목·설명에서 읽음 |

**알림**

| 문제 | 해결 |
|---|---|
| [003](./docs/troubleshooting/003-duplicate-notification.md) 알림이 두 번 오거나 끝없이 다시 옴 | 한 채널로만 보내고 보낸 뒤 쉬는 시간 |
| [004](./docs/troubleshooting/004-bundle-notification-first-only.md) 묶음 알림에서 첫 영양제만 먹음 처리 | 묶인 알림 전부 처리 |
| [010](./docs/troubleshooting/010-night-alarm-missing.md) 밤에 만든 아침 알림이 안 옴 | 날짜와 시각을 함께 저장 |

**화면과 디자인**

| 문제 | 해결 |
|---|---|
| [011](./docs/troubleshooting/011-settings-loading-flash.md) 설정에 갈 때마다 "로딩 중" | 받은 값을 나눠 쓰고 미리 받기 |
| [012](./docs/troubleshooting/012-profile-edit-always-fails.md) 내 정보 수정이 늘 실패 | 주석 처리된 저장 함수 되살림 |
| [013](./docs/troubleshooting/013-theme-copy-stopped.md) 디자인을 바꿨는데 운영 색이 그대로 | 생성 파일은 손대지 않고 비교 검사 추가 |
| [014](./docs/troubleshooting/014-pretendard-hangul-missing.md) 한글이 Pretendard로 안 보임 | 한글 글꼴을 뒤에 불러옴 |
| [015](./docs/troubleshooting/015-visual-diff-frozen-clock.md) 화면 비교가 빈 화면을 "같다"고 함 | 시계 대신 날짜만 고정 |
| [026](./docs/troubleshooting/026-scrollbar-layout-shift.md) PC에서 화면을 바꿀 때마다 앱이 흔들림 | 스크롤바 자리를 늘 비워 둠 |

**백엔드와 운영**

| 문제 | 해결 |
|---|---|
| [005](./docs/troubleshooting/005-llm-silent-failure.md) 성분 분석이 오류 없이 조용히 실패 | LLM 설정을 바로잡고 예비 모델 |
| [006](./docs/troubleshooting/006-png-rgba-500.md) PNG를 올리면 500 | 투명 배경을 흰 배경에 합쳐 저장 |
| [007](./docs/troubleshooting/007-build-context-6gb.md) 빌드에 6.56GB가 들어감 | 빌드 제외 목록 |
| [008](./docs/troubleshooting/008-gms-proxy-to-official-api.md) 교육용 프록시가 끊겨 LLM·OCR 호출이 막힘 | 공식 API로, 제공자를 설정으로 분리 |
| [016](./docs/troubleshooting/016-groq-model-404.md) 쓰던 LLM 모델이 사라짐 | 새 모델로, 설정으로 분리 |
| [018](./docs/troubleshooting/018-compose-recreated-mysql.md) AI 서버만 바꾸려다 공유 MySQL이 2~3분 멈춤 | 바로 복구, `--no-deps`와 `--dry-run` 규칙 |
| [025](./docs/troubleshooting/025-deploy-checked-too-early.md) 배포가 끝났다고 너무 일찍 판단 | 컨테이너가 새로 떴는지까지 확인 |

## 구조

```
사용자 (PWA)
  │ HTTPS
Cloudflare → Traefik (ARM 서버, Docker Compose)
  ├─ yaksok-front    Next.js 16 · React 19 · Astryx
  ├─ yaksok-back     Spring Boot 3.5 · Java 17 · MySQL · 토큰 버킷 · 서킷 브레이커
  │                  식약처 Open API · NAVER 검색 · Groq
  └─ yaksok-fastapi  AI 서버: 병 찾기(YOLO ONNX) · 글자 읽기(RapidOCR) · 성분표 읽기, 입장 제한
배포: master에 머지하면 Jenkins가 바로 빌드·배포
```

자세한 구조와 흐름: [시스템 아키텍처](./docs/ARCHITECTURE.md)

## 쓴 데이터

| 데이터 | 출처 | 쓰는 곳 |
|---|---|---|
| 건강기능식품 제품 (제품명, 기능성, 섭취 방법, 원료·함량 기준) | 식품의약품안전처 식품안전나라 건강기능식품 품목제조신고 | 제품 DB 39,794개, AI 서버의 이름 목록 39,805개 |
| DB에 없는 제품 | 식품안전나라 C003 실시간 조회, NAVER API HUB 웹문서 검색 | 찾아보기 (출처를 붙여 저장) |
| 성분 사전 (365개, 하루 섭취량 범위, 단위) | 식품안전나라 건강기능식품 기능성 원료(고시형) I2710 | 성분 맞추기, 주의 단계 |
| 상한섭취량 (성인, 성별·나이별 17개 영양소) | 보건복지부 2025 한국인 영양소 섭취기준 요약표 | 위험 단계 |
| 질환 목록 (55개) | 프로젝트 기간에 만든 `disease.csv` | 내 정보의 질환 선택 |
| 병·상자 사진 (YOLO 학습) | 공개 이미지 수집, 자동 라벨링, 사람 검수 ([데이터 파이프라인](./DataPipeLine/PROJECT_REPORT.md)) | 병 찾기 모델 |

## DB 구조

![약속 DB 구조 (ERD)](./docs/assets/erd.png)

- 공용: 제품(`product`), 제품별 성분(`product_ingredient`), 성분 사전(`ingredient`), 상한섭취량(`intake_upper_limit`)
- 사용자별: 내 영양제(`user_product`)가 가운데. 복용 알림, 알림 기록, 날짜별 복용, DB에 없는 제품의 성분(`user_product_ingredient`, 사람이 확인한 값)
- 회색: 운영에서 꺼 둔 푸시 토큰, 코드에 아직 연결하지 않은 날짜별 복용 기록

## 기술 스택

| 영역 | 기술 |
|---|---|
| 프론트 | Next.js 16 (App Router) · React 19 · TypeScript · [Astryx](https://github.com/meta/astryx) · Framer Motion · PWA |
| 백엔드 | Spring Boot 3.5 · Java 17 · JPA · MySQL · Spring Security(JWT) · SSE · Resilience4j · ShedLock |
| AI 서버 | FastAPI · YOLO11 · ONNX Runtime · RapidOCR(PP-OCRv5 한국어) |
| 데이터 | Ultralytics · Albumentations · OpenCV · 직접 만든 라벨 검수 도구 |
| 인프라 | Docker · Jenkins · Traefik · Cloudflare · k6 |
| 작업 방식 | Claude Code로 분석·구현·검증, 사람이 결정과 검토 ([AGENT.md](./AGENT.md)) |

## 문서

| 문서 | 내용 |
|---|---|
| [시스템 아키텍처](./docs/ARCHITECTURE.md) | 구성, 분석·찾아보기·알림·인증 흐름, 자원을 지키는 장치, 배포 |
| [기능 지도](./docs/FEATURES.md) | 기능별 요구사항과 상태, 코드에 박힌 값, 알려진 문제, 파일·함수별 설명 |
| [트러블슈팅](./docs/troubleshooting/README.md) | 문제마다 증상, 원인, 해결, 교훈 |
| [AGENT.md](./AGENT.md) | AI로 어떻게 작업했는지, 하네스(규칙·도구·검증)를 어떻게 만들었는지 |
| [개발 여정](./docs/DEVELOPMENT_HISTORY.md) | 프로젝트 기간부터 이후 개선까지, 왜 그렇게 했는지 |
| [변경 이력](./docs/history/README.md) | 프론트, 백엔드, 인프라, 보안, 디자인별 날짜순 기록 |
| **보고서** | |
| [AI 분석: 외부 API 없이](./docs/report/AI_ONNX_REPORT.md) | ONNX + RapidOCR로 바꾼 이유, 방식, 정확도, 한계 |
| [부하 시험과 임계점](./docs/report/LOAD_TEST_REPORT.md) | k6로 운영 서버에서 잰 한계, 토큰 버킷·입장 제한·서킷 브레이커 |
| [DB에 없는 제품 찾기](./docs/report/PRODUCT_LOOKUP_REPORT.md) | 우리 DB, 식약처, 인터넷 순서. 틀린 값을 넣지 않는 방법과 한계 |
| [개인 등록 (성분표)](./docs/report/UNKNOWN_PRODUCT_REPORT.md) | 성분표 사진, 사람 확인, 내 제품에만 저장. 추측하지 않는 원칙 |
| [알림 시스템](./docs/report/NOTIFICATION_REPORT.md) | SSE/FCM 라우팅, 묶음 발송, 알림이 안 오던 원인 12가지 |
| [디자인 개선](./docs/report/DESIGN_REPORT.md) | 로딩 깜빡임, 휴대폰 크기 대응, Astryx, 방향 A |
| [OCR: PaddleOCR에서 Google Vision으로](./docs/report/OCR_PIPELINE_TECHNICAL_REPORT.md) | 프로젝트 당시의 전환과 ARM 세그폴트 분석 (2026-06 기록) |
| [데이터 파이프라인](./DataPipeLine/PROJECT_REPORT.md) | YOLO 모델 V1부터 V3까지 (mAP@50 0.814) |
| [배포 설정](./deploy/README.md) | 운영 서버의 약속 compose와 변수 이름 |

## 시작하기

```bash
# 프론트 (http://localhost:3000)
cd frontend && npm ci && npm run dev

# 백엔드 (MySQL, JWT_SECRET 등 환경변수 필요: backend/yaksok/README.md)
cd backend/yaksok && ./gradlew bootRun

# AI 서버 (운영과 같은 방식, 외부 API 없음, 모델 파일 필요: fastapi/README.md)
cd fastapi && pip install -r requirements-onnx.txt && uvicorn app.main_onnx:app --port 8000
```

## 팀

팀장 박창희 · 팀원 하윤철, 박종현, 이유정, 허승, 김태희 (SSAFY 2026-01~02). 2026-11 이후 개선은 박창희.
