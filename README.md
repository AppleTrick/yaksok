# 약속 (Yak-Sok)

> 영양제 병을 찍으면 어떤 제품인지 찾아 성분을 보여 주고, 지금 먹는 것과 합쳐 하루 상한을 넘는지 알려 주고, 먹을 시간에 알려 주는 앱

🔗 **써 보기**: https://yaksok.changhee.dev

![약속 화면: 홈, 스캔 결과, 리포트, 알림, 내 영양제](./docs/assets/screens.png)

## 무엇을 하나요

| 기능 | 내용 |
|---|---|
| 찍어서 찾기 | 사진에서 영양제 병·상자를 찾고(YOLO), 라벨 글자를 읽어(OCR), 식약처 제품 목록에서 이름을 찾는다. 확실하지 않으면 사람이 고른다 |
| 안전 확인 | 지금 먹는 영양제와 합친 성분량을 하루 상한과 비교해 신호등으로 보여 준다 |
| 제때 알림 | 먹을 시간에 앱 안에서 알린다(SSE). 안 먹으면 10분 간격으로 세 번까지. 푸시(FCM)는 구현돼 있고 지금 운영에서는 꺼 두었다 |

## 지금 상태 (2026-11-29)

SSAFY 프로젝트(2026-01~02)와 운영 대응(~06)을 거쳐 2026-11부터 다시 고치고 있다. 운영에 올라간 것과 코드에만 있는 것을 나눠 적는다.

| 부분 | 운영 | 코드 (배포 전) |
|---|---|---|
| AI 분석 | YOLO + **Google Vision + Gemini** (`/ai/v1/analyze2`) | 외부 API 없는 **YOLO(ONNX) + RapidOCR + 제품명 맞추기** (`/ai/v1/analyze3`). 측정까지 끝남 |
| 화면 | Astryx 디자인 시스템 + 방향 A(따뜻한 루틴 + AI 신호) | 같음 |
| 알림 | 시각·요일·방해금지 저장, 10분 간격 최대 3회 | 같음 |
| 제품 DB | 식약처 데이터 **제품 39,794개, 제품별 성분 124,089행** (2026-11-29 적재, 성분 적재율 52% → 84.8%) | 다음: 품목제조번호로 제품 구분, 바코드·별칭 ([DB 재구축 계획](./docs/plan/DB_REBUILD_PLAN.md)) |

## 숫자로 본 개선

같은 PC(Ryzen 5 7640HS)에서 AI 서버만 잰 값이다. 운영 서버(ARM 2코어)에서는 새 방식이 한 장 약 4초, 1분에 약 21장이다 (옛 경로는 앱 기준 7~12초).

| 항목 | 프로젝트 당시 (YOLO PyTorch + PaddleOCR) | 지금 (ONNX + RapidOCR) |
|---|---|---|
| 사진 한 장, 혼자 쓸 때 p50 | 10.5초 | **1.6초** |
| 처리량 | 초당 0.12장 | 초당 약 1.4장 |
| 동시 4명 p95 | 53.1초 | 3.9초 |
| 메모리 | 2.6~2.8GB | 1.8GB 이하 |
| 몰릴 때 | 메모리가 계속 늘어남 (32명에서 9.8GB) | 동시 12건 넘으면 503 + 다시 시도 시각 |

정확도는 아직 자랑할 수준이 아니다. 이름이 보이는 실제 사진 18장 중 **정답 8, 판별 불가 6, 틀린 후보 4**다. 병 사진이 적어 병 인식률은 아직 모른다. 자세한 내용: [AI 분석 리포트](./docs/report/AI_ONNX_REPORT.md), [부하 시험 리포트](./docs/report/LOAD_TEST_REPORT.md)

## 구조

```
사용자 (PWA)
  │ HTTPS
Cloudflare → Traefik (ARM 서버, Docker Compose)
  ├─ yaksok-front    Next.js 16 · React 19 · Astryx
  ├─ yaksok-back     Spring Boot 3.5 · Java 17 · MySQL ── Groq(성분 정제, 옛 경로)
  └─ yaksok-fastapi  AI 서버 (사진 분석)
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
| [트러블슈팅](./docs/TROUBLESHOOTING.md) | 문제별 증상 → 원인 → 수정 |
| **보고서** | |
| [AI 분석: 외부 API 없이](./docs/report/AI_ONNX_REPORT.md) | ONNX + RapidOCR로 바꾼 이유, 방식, 정확도, 한계 (2026-11) |
| [부하 시험과 임계점](./docs/report/LOAD_TEST_REPORT.md) | 동시 처리 한계, 입장 제한과 토큰 버킷 (2026-11) |
| [알림 시스템](./docs/report/NOTIFICATION_REPORT.md) | SSE/FCM 라우팅, 묶음 발송, 알림이 안 오던 원인 12가지 |
| [디자인 개선](./docs/report/DESIGN_REPORT.md) | 로딩 깜빡임, 휴대폰 크기 대응, Astryx, 방향 A (2026-11) |
| [OCR: PaddleOCR → Google Vision](./docs/report/OCR_PIPELINE_TECHNICAL_REPORT.md) | 프로젝트 당시의 전환과 ARM 세그폴트 분석 (2026-06 기록) |
| [데이터 파이프라인](./DataPipeLine/PROJECT_REPORT.md) | YOLO 모델 V1 → V3 (mAP@50 0.814) |
| **계획** | |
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

# AI 서버 — 새 경로 (외부 API 없음, 모델 파일 필요: fastapi/README.md)
cd fastapi && pip install -r requirements-onnx.txt && uvicorn app.main_onnx:app --port 8000

# AI 서버 — 운영 중인 옛 경로 (Google Vision 키 필요)
cd fastapi && pip install -r requirements.txt && uvicorn app.main:app --port 8000
```

## 팀

팀장 박창희 · 팀원 하윤철, 박종현, 이유정, 허승, 김태희 (SSAFY 2026-01~02). 2026-11 이후 개선은 박창희.
