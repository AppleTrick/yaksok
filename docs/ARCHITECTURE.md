# 시스템 아키텍처

2026-11-29 기준. 운영에 올라간 것과 코드에만 있는 것(배포 전)을 나눠 적는다.

## 전체 구성

```
사용자 (PWA / 브라우저)
   │ HTTPS
Cloudflare
   │
Traefik (리버스 프록시, TLS) ── ARM(linux/arm64) 서버, Docker Compose
   ├─ yaksok-front    Next.js 16 · React 19 · Astryx (화면)
   │       │  /api/v1/*  (쿠키의 JWT)
   ├─ yaksok-back     Spring Boot 3.5 · Java 17
   │       ├─ MySQL           사용자, 제품·성분, 내 영양제, 알림
   │       ├─ Groq            옛 분석 경로의 성분 정제 LLM (새 경로는 부르지 않음)
   │       └─ SSE             앱을 연 동안의 알림
   └─ yaksok-fastapi  AI 서버 (사진 분석, CPU 1.5 · 메모리 1.5GB 한도)
           YOLO(ONNX) + RapidOCR + 제품명 맞추기 (/ai/v1/analyze3, 2026-11-29부터 운영)
           성분표 줄 읽기 (/ai/v1/ocr)
           (옛 경로 YOLO + Google Vision + Gemini, /ai/v1/analyze2 는 코드에만 남김)

배포: master 푸시 → Jenkins → git pull → docker compose up -d --build (back, fastapi, front)
```

- AI 분석은 별도 서버다. 파이썬 생태계에서 모델을 돌리고, CPU를 많이 쓰는 분석이 로그인·알림 API를 느리게 하거나 같이 죽이지 않게 한다.
- AI 서버는 밖으로 열려 있지 않다. 백엔드만 도커 안쪽 주소(`yaksok-fastapi:8000`)로 부른다.
- AI 서버는 DB를 모른다. 제품 이름 후보만 돌려주고, DB 조회·섭취량 계산·저장은 백엔드가 한다.
- 운영 compose와 환경변수는 서버에 있다 (git 아님). 약속 부분과 변수 이름은 [deploy/](../deploy/README.md)에 적고, 바꿀 때는 그곳을 먼저 고친다.

## 저장소 구조

```
yaksok/
├── backend/yaksok/          Spring Boot
│   └── src/main/java/com/ssafy/yaksok/
│       ├── analyze/         사진 분석 요청, 결과 정리(ScanResultService), 과다 섭취 계산, 성분표 해석(label/)
│       ├── notification/    알림 스케줄·라우팅·묶음, 방해금지
│       ├── product/ intake/ ingredient/ disease/ user/ auth/
│       └── global/          보안, 요청 제한(RateLimiter), LLM, 공통
├── frontend/                Next.js (화면 작업 규칙: frontend/DESIGN.md)
│   ├── src/app/             화면 (App Router)
│   ├── src/features/        화면별 기능
│   ├── src/themes/yaksok/   Astryx 테마 (앱이 읽는 복사본, 편집기가 씀)
│   ├── themes/yaksok/       Astryx 테마 원본
│   └── tools/visual/        화면 비교, 크기 검사
├── fastapi/
│   ├── app/main.py          옛 AI 서버 (analyze, analyze2)
│   ├── app/main_onnx.py     새 AI 서버 (analyze3, ocr), onnx.Dockerfile — 운영
│   ├── app/scan/            ONNX 파이프라인, 제품명 맞추기, 성분표 줄 묶기
│   └── tools/k6/            k6 부하 측정 스크립트
├── DataPipeLine/            YOLO 학습 데이터·파이프라인 (오프라인)
└── docs/                    문서
```

## 흐름

### 1. 사진 분석

```
카메라 / 갤러리 → 사진 확인 → POST /api/v1/analyze (백엔드)
  → 토큰 버킷 (사용자별: 5장까지 바로, 그 뒤 10초에 1장. 넘으면 429)
  → AI 서버 호출 (서킷 브레이커: 10건 중 50% 실패면 10초 차단)
       새 경로 analyze3: 입장 제한 (동시 4, 대기 8, 넘으면 503 + Retry-After)
         YOLO(ONNX)로 병·상자 찾기 → RapidOCR로 글자 읽기 → 이름 39,805개와 비교
       옛 경로 analyze2: YOLO → Google Vision(물체 + OCR) → Gemini로 제품명 정제
  → 백엔드: 후보를 DB에서 찾고 내 섭취량과 합쳐 성분별 상태(안전/상한 넘음/상한 모름)
       (옛 경로는 DB에 없는 제품의 성분을 Groq LLM이 만들어 저장한다. 새 경로는 하지 않는다)
  → 화면: 분석 결과 (찾은 상자, 단계별 시간, 후보 고르기) → 리포트 → 등록 (알림 자동 생성)
```

### 1-1. DB에 없는 제품

```
분석 결과 "목록에 없어요" / 직접 추가 "성분표로 성분까지" → 성분표 사진
  → POST /api/v1/analyze/label → AI 서버 /ai/v1/ocr (줄 단위 OCR)
  → 백엔드: 성분 사전 365개 + 별칭으로 이름, 기준 단위로 함량 (LLM 없음, 저장 안 함)
  → 화면: 사람이 숫자 확인·수정, 사전에 없는 줄은 넣지 않고 보여 줌
  → POST /api/v1/products/user/custom → user_product + user_product_ingredient(내 제품에만) + 알림
     + unknown_product_report (못 찾은 이름, 사용자 정보 없음)
  → 과다 섭취 합산 = 공용 제품 성분 + 내가 확인한 성분
```

자세한 내용: [DB에 없는 영양제 리포트](./report/UNKNOWN_PRODUCT_REPORT.md)

### 자원을 지키는 장치

| 장치 | 어디 | 방식 |
|---|---|---|
| 토큰 버킷 | 백엔드, 사용자별 | 5장 연속, 그 뒤 10초에 1장 (사진 분석·성분표 합쳐서). 넘으면 429 |
| 입장 제한 | AI 서버 | 세마포어 동시 2 + 대기 8, 8초. 넘으면 503 + Retry-After |
| 서킷 브레이커 | 백엔드 → AI 서버 | 10건 중 50% 실패면 10초 차단, 3건 시험 후 회복. 4xx·503은 장애로 안 셈 |
| 타임아웃, 한도, 준비 확인 | 백엔드, 도커 | 30초, CPU 1.5·메모리 1.5GB, `/ready` healthcheck |

운영 서버에서 k6로 잰 한계: 사진 분석을 동시에 하는 사람 2명까지 p95 10초 안, 4명부터 일부 503 ([부하 리포트](./report/LOAD_TEST_REPORT.md)).

자세한 내용: [AI 분석 리포트](./report/AI_ONNX_REPORT.md), [부하 시험 리포트](./report/LOAD_TEST_REPORT.md)

### 2. 알림

```
스케줄러 (매분, ShedLock) → 보낼 알림 (켜짐, 안 먹음, 시각·요일, 미룸 시각 지남)
  → 사용자·시각별 묶기 → 방해금지 확인
  → SSE 연결됨 → SSE로 보냄 (FCM 푸시 경로는 구현돼 있고 지금 운영에서는 꺼 둠)
  → 실제로 보냈을 때만 기록, 10분 뒤 다시 (최대 3회). 날짜가 바뀌면 새로 시작
화면: 보고 있으면 토스트, 숨겨져 있으면 시스템 알림. 같은 ID는 10초에 한 번
```

자세한 내용: [알림 리포트](./report/NOTIFICATION_REPORT.md)

### 3. 인증

```
이메일 로그인 → 백엔드가 JWT를 쿠키(HttpOnly, SameSite=Lax)로 심음
→ JwtAuthenticationFilter가 요청마다 확인. 로그인 시도는 계정별 10번, 30초에 1번
```

- 서명 키(`JWT_SECRET`)가 비어 있거나 공개된 값이면 백엔드가 시작하지 않는다.
- 시험 로그인은 `TEST_LOGIN_ENABLED=true`일 때만 열린다.
- Firebase 푸시와 카카오 로그인은 구현돼 있고, 포트폴리오로 보여 주는 지금 단계에서는 운영에서 꺼 두었다 (2026-11-29 결정, 운영 변수는 빈 값). 키를 넣으면 다시 켤 수 있다.

## 데이터 파이프라인 (오프라인, DataPipeLine/)

```
공개 데이터 수집 → YOLO-World 자동 라벨링 → review_labels.py 사람 검수
  → Albumentations 증강 → Negative Sampling(영양제 없는 배경) → YOLO11m 학습 (V3 mAP@50 0.814)
  → Version3.pt → (새 경로) ONNX로 변환 (fastapi/tools/export_onnx.py)
```

## 한계와 다음 단계

| 한계 | 원인 | 다음 단계 |
|---|---|---|
| 2코어 서버에서 사진 분석 동시 2~3명이 한계 | 병 찾기(YOLO)가 PC보다 6배 느림 (2.4초) | 입력 크기 줄이기·int8 양자화 비교, 서비스 전체 k6 시나리오 |
| 성분 사전에 없는 원료는 계산에서 빠짐 | 사전 365개 | 사전 보강, `unknown_product_report`로 우선순위 |
| 제품을 이름으로만 구분 (동명 제품 4,060행이 하나로 합쳐짐) | CSV에 품목제조번호가 없음 | [DB 재구축 계획](./plan/DB_REBUILD_PLAN.md) 3단계 (식약처 API) |
| 요청 제한, SSE 연결이 서버 메모리에 있음 | 서버 한 대 기준 | 여러 대로 늘릴 때 Redis |
| `ddl-auto: update`와 `schema.sql` 병행 | | Flyway |
| 백엔드 테스트 51개 중 17개 실패 | 모두 테스트용 스프링 환경 기동 실패 | 고치고 배포 전에 돌리기 (지금 배포는 `-x test`) |
