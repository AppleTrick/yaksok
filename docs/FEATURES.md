# 기능 지도

약속의 기능마다 무엇을 해야 하는지, 어느 파일이 맡는지, 지금 어디까지 되는지를 한곳에 모았다. 2026-11-30 기준이다.

윗부분(요구사항부터 알려진 문제까지)은 사람이 쓴다. 아래 "파일별 목록"은 코드 주석에서 만든다.

- 파일 맨 위 주석: `기능`, `하는 일`, `연결`, `주의` 네 줄
- 함수·컴포넌트·API 바로 위: 한 줄 설명
- 코드를 고치면 주석도 고치고 `node tools/features/build.mjs`로 아래 목록을 다시 만든다. `--check`를 붙이면 어긋났는지만 본다

## 기능별 요구사항과 상태

상태는 세 가지로 적는다. **운영**은 지금 서비스에서 돈다. **꺼 둠**은 코드는 있고 운영 설정 값을 넣지 않았다. **안 됨**은 화면은 있는데 실제로 동작하지 않는다.

| 기능 | 해야 하는 일 | 상태 | 대표 파일 |
|---|---|---|---|
| 사진 분석 | 영양제 병 사진 한 장에서 병마다 제품 이름 후보를 찾는다. 확실하지 않으면 추측하지 않고 고르게 한다 | 운영 (analyze3) | `frontend/src/features/scan/ScanScreen.tsx`, `fastapi/app/main_onnx.py`, `backend/.../analyze/service/AnalyzeService.java` |
| DB에 없는 제품 찾기 | 후보가 없으면 우리 DB, 식약처, 인터넷 순서로 찾는다. 인터넷 정보에는 "식약처 정보에 없어서 인터넷으로 검색한 정보입니다"를 붙인다 | 운영 | `backend/.../product/lookup/ProductLookupService.java` |
| 성분표로 직접 등록 | 그래도 없으면 성분표 사진을 읽어 사람이 확인한 값만 내 제품으로 저장한다 | 운영 | `frontend/src/features/label/LabelRegisterScreen.tsx`, `backend/.../analyze/label/LabelService.java` |
| 과다 섭취 판단 | 지금 먹는 영양제와 새 제품의 성분을 하루 양으로 맞춰 더한다. 주의(식약처 기능성 범위)와 위험(2025 섭취기준 상한)을 알린다 | 운영 | `backend/.../analyze/service/OverdoseCheckService.java` |
| 영양제 리포트 | 고른 제품의 성분과 판단 결과를 보여 준다. 알림 시간을 정해 한 번에 등록한다 | 운영 | `frontend/src/app/report/page.tsx` |
| 내 영양제 | 등록한 영양제 목록, 직접 등록, 삭제. 아이콘은 색 하나에 모양 9가지 중 사용자가 고르고, 고르지 않으면 이름으로 짐작한다 | 운영 | `frontend/src/app/my-supplements/page.tsx`, `frontend/src/features/my-supplements/icons.tsx`, `backend/.../product/controller/ProductController.java` |
| 홈 | 지금 먹을 영양제와 오늘 일정, 먹음 표시 | 운영 | `frontend/src/app/page.tsx` |
| 복용 알림 | 정한 시각에 알린다. 화면이 열려 있으면 SSE, 아니면 FCM 푸시. 방해금지 시간, 미루기 | 운영 (SSE), 꺼 둠 (FCM) | `frontend/src/features/alarms/AlarmsScreen.tsx`, `backend/.../notification/service/NotificationService.java` |
| 복용 기록 | 오늘 무엇을 먹었는지 표시한다 | 운영 (뜻이 섞임, 아래 문제 2) | `backend/.../intake/service/IntakeService.java` |
| 로그인·가입 | 이메일 가입과 로그인, 카카오 로그인, 비밀번호 찾기 | 운영 (이메일), 꺼 둠 (카카오), 안 됨 (비밀번호 찾기) | `frontend/src/features/login/index.tsx`, `backend/.../auth/controller/AuthController.java` |
| 내 정보 | 내 정보 보기·고치기, 비밀번호 변경, 탈퇴, 로그아웃 | 운영 (보기·고치기·로그아웃), 안 됨 (비밀번호 변경, 탈퇴) | `frontend/src/features/mypage/MyPageScreen.tsx`, `backend/.../user/controller/UserController.java` |
| 질환 | 내 정보에서 내 질환을 고른다 (55개) | 운영 (고르기만, 분석과 판단에는 아직 쓰지 않음) | `backend/.../disease/`, `frontend/src/app/mypage/edit/page.tsx` |

`backend/...`는 `backend/yaksok/src/main/java/com/ssafy/yaksok`다.

## 흐름

사진 분석부터 등록까지

1. 화면 `/camera`에서 찍거나 앨범 사진을 고른다 (`CaptureStep`)
2. 백엔드 `POST /api/v1/analyze`가 요청 수를 세고(10초에 5번) AI 서버 `/ai/v1/analyze3`에 사진을 넘긴다. AI 서버가 멈추면 서킷 브레이커가 끊는다
3. AI 서버는 YOLO(ONNX)로 병을 찾고 RapidOCR로 글자를 읽어 식약처 제품 이름 목록과 견준다
4. 백엔드가 후보 이름으로 DB 제품과 성분을 붙인다
5. 화면 `ScanScreen`에서 병마다 후보를 고른다. 후보가 없으면 `POST /api/v1/products/lookup`으로 찾아보거나 성분표로 등록한다
6. `/report`에서 지금 먹는 영양제와 합쳐 과다 섭취를 보여 준다. 알림 시간을 정해 `POST /api/v1/products/user`로 등록한다

알림

1. 등록할 때 알림이 함께 만들어진다 (`UserProductNotificationService`)
2. `NotificationScheduler`가 매분 돈다. 서버가 여러 대여도 ShedLock으로 한 곳에서만 돈다
3. 같은 시각 알림은 묶어서 보낸다. 화면이 열려 있으면 SSE, 아니면 FCM(운영에서 꺼 둠)
4. 화면은 토스트로 띄우고 먹음(`PUT /taken`) 또는 미루기(`PUT /snooze`, 10분)를 서버에 보낸다

로그인

1. `POST /api/v1/auth/login`이 쿠키(액세스·리프레시 토큰)를 심는다. 같은 이메일로 30초에 10번까지
2. 화면 `proxy.ts`는 쿠키가 있는지만 보고 보호된 화면을 막는다. 토큰이 맞는지는 백엔드 `JwtAuthenticationFilter`가 본다

## 코드에 박힌 값

설정으로 빼지 않은 값이다. 바꾸려면 코드를 고쳐 다시 배포해야 한다.

| 값 | 어디 | 지금 값 |
|---|---|---|
| 시험 로그인 계정 | `UserService.getTestUser` | 사용자 1번 |
| 토큰 유효 시간 | `JwtTokenProvider` | 액세스 60분, 리프레시 24시간 |
| CORS 허용 주소 | `SecurityConfig` | localhost:3000, 운영 주소 |
| 바깥 API 주소 | `KakaoOAuthClient`, `FoodSafetyClient`, `WebClients` | 카카오, 식약처, 네이버 |
| 요청 제한 | `AnalyzeController`, `AuthController`, `ProductController` | 분석 10초 5번, 로그인 30초 10번, 찾아보기 20초 3번 |
| 스레드 수 | `AsyncConfig`, `AsyncExecutorConfig`, `SchedulerThreadPoolConfig` | 8, 4~10, 5~10, 2 |
| 방해금지 기본값 | `NotificationSettingResponse.off` | 22:00~07:00 |
| 미루기 간격 | `Notification.REMIND_INTERVAL` | 10분 |
| 제품 이름 확정 점수 | `fastapi/app/scan/onnx_pipeline.py` | 후보 0.35, 확정 0.6, 2등과 차이 0.1 |
| 화면 나이대 | `frontend/src/app/signup/page.tsx` | 10대~'60대+' |

## 알려진 문제

고치려면 판단이 필요해 목록으로만 남긴 것이다. 안 쓰는 import, 오타, 안 쓰는 변수처럼 작은 것은 이번에 바로 고쳤다.

### 동작하지 않는 기능

1. 비밀번호 변경: 화면은 `PUT /api/v1/user/password`를 부르는데 백엔드에 그 주소가 없다. 늘 실패한다
2. 회원 탈퇴: 화면은 `DELETE /api/v1/user/me`를 부르는데 백엔드에 없다. `UserService.deleteUser`는 있지만 부르는 API가 없다. 지우면 내 영양제·알림이 외래 키로 걸릴 수 있다
3. 비밀번호 찾기: 화면이 1.5초 기다린 뒤 "메일을 보냈어요"를 보여 줄 뿐 메일을 보내지 않는다. 백엔드 API도 없다

### 뜻이 섞이거나 어긋난 것

1. 나이대: 가입 화면은 '60대+'를 SIXTY 하나로만 보낸다. 백엔드는 70대 이상 값도 받는다
2. 복용 기록: `user_product.active` 한 칸을 "복용 중"과 "오늘 먹음" 두 뜻으로 쓴다. 날짜별 기록 표(`intake_record`)와 이어져 있지 않다
3. 성분 이름: 별칭 표의 기준 이름 77개 중 54개가 DB 성분 이름과 다르다 ([성분 이름 통일](./plan/INGREDIENT_NORMALIZATION_PLAN.md))
4. IU 환산표가 두 곳에 있다: `analyze/label/LabelParser`, `global/common/unit/IUConverter`
5. 알림 API가 화면에 두 벌 있다: `features/alarms/api.ts`, `features/notification/api/notificationApi.ts`
6. `notification_setting`의 `user_id`에 고유 조건이 없다. 옛 칸 `isTaken`, `next_notify`가 남아 있다
7. `notification_log`에 쓰는 코드가 없다 (지우기만 한다)
8. AI 서버 메트릭(`/metrics`)과 트레이싱은 예전 서버(`main.py`)에만 붙어 있다. 운영 서버(`main_onnx.py`)에는 없다

### 성능

1. `GET /api/v1/products/search`: 결과 개수 제한 없이 성분까지 함께 읽는다. 지금 화면은 이 API를 부르지 않는다
2. 요청 제한과 SSE 연결을 서버 메모리에 둔다. 서버를 두 대로 늘리면 나눠 세게 된다

### 안 쓰는 코드

지울지 정해야 한다. 지금은 남겨 두었다.

- 백엔드 클래스: `ProductMatchResult`, `NotificationLogRequest`, `SimilarityCalculator`, `ProductMatchingService`, `FcmTokenProvider`(빈 클래스)
- 백엔드 메서드: `UserService.deleteUser`·`findByUserEmail`, `JwtTokenProvider.createRefreshToken`, `CookieUtil.createRefreshToken`·`deleteRefreshToken`, `IngredientNameNormalizer.isKnownIngredient`·`getAllStandardNames`, `Ingredient.getRecommendedAmount`, `NotificationService.sendTestNotification`·`verifyNotificationLog`, `FcmTokenService.updateTokenActive`·`existedByUserId`, `FcmSender.sendAndroid`, `AsyncExecutorConfig.notificationExecutor`
- 통째로 주석 처리된 백엔드 파일 12개와 시험 1개: 아래 "머리 설명이 없는 파일"
- 시험용 주소: `GET /api/v1/analyze/test`(아무 일도 안 함), `GET /api/v1/notification/test`(시험 알림)
- `AuthController` 안의 주석 처리된 카카오 가입 API
- 예전 분석(analyze2)에서만 쓰는 백엔드 코드: `OcrAnalysisService`의 LLM 제품·성분 만들기, 단위 변환 사슬, 프롬프트. 되돌릴 때를 위해 남겼다
- AI 서버 예전 방식 전체: `fastapi/app/main.py`, `api/`, `services/`, `observability.py`, `utils.py`. 운영은 `main_onnx.py`다
- 프론트 파일: 아무도 import 하지 않는 파일과, 그런 파일에서만 쓰는 파일이다
  - 사진 분석 예전 화면: `features/camera/index.tsx`, `ResultStep`, `ReviewStep`, `common/ActionButton`, `common/LoadingOverlay`
  - 비밀번호 찾기 세 단계: `features/find-password/index.tsx`, `VerifyCodeForm`, `ResetPasswordForm`
  - 리포트 예전 칸 6개: `features/report/components/*`
  - 내 영양제 검색 흉내: `my-supplements/api/searchApi.ts`, `mockData.ts`
  - 알림 예전 코드: `components/NotificationModal`, `FCMPermissionBanner`, `FCMPermissionRequest`, `hooks/useNotification`, `hooks/useNotificationSettings`, `api/index.ts`, `utils/apiMapper`, `utils/validation`
  - 그 밖: `features/signup/index.tsx`, `constants/colors.ts`, `app/settings/styles.css`
  - `supplementApi.ts`에서는 등록(self)과 삭제만 쓴다

### 시험

- 백엔드 시험 3개 파일(5개 클래스)이 스프링 환경을 띄우지 못해 17개가 실패한다. 이번 작업 전부터 그랬다

### 이름

- 패키지 이름 `security/contants`는 constants의 오타다. 고치면 import가 모두 바뀌어 남겼다

## 데이터 파이프라인 (`DataPipeLine/`)

YOLO 병 찾기 모델을 만든 기록이다. 서비스 코드에서는 부르지 않는다.

| 폴더·파일 | 내용 |
|---|---|
| `Main_Pipeline/01_Labeling` | 예전 모델로 반자동 라벨을 달고(`auto_label.py`) 화면에서 하나씩 검수한다(`review_labels.py`) |
| `Main_Pipeline/02_Preprocessing` | COCO에서 병이 없는 사진을 뽑아 틀린 예로 넣은 뒤 V3 학습 묶음을 만든다 |
| `Main_Pipeline/04_Training` | V3 학습 노트북 |
| `Legacy_History/` | V1, V2 학습 스크립트와 가중치 |
| `Analysis_Report.ipynb`, `results.csv`, `results.png` | 버전별 성능 비교 |
| `PROJECT_REPORT.md`, `TECHNICAL_REPORT.md`, `Plan.md` | 과정과 결과 보고서 |

운영 AI 서버는 여기서 나온 V3 모델을 ONNX로 바꿔 쓴다 (`fastapi/tools/export_onnx.py`, `fastapi/model/Version3.onnx`).

## 파일별 목록

<!-- 파일별 목록: 자동 생성 시작 (node tools/features/build.mjs) -->

코드 주석에서 만든 목록이다. 파일 312개 중 머리 설명이 있는 파일 294개, 한 줄 설명 488개.

경로 줄임: `back/` = backend/yaksok/src/main/java/com/ssafy/yaksok/, `back-test/` = 같은 곳의 test, `front/` = frontend/src/, `ai/` = fastapi/

| 기능 | 파일 수 |
|---|---|
| [사진 분석](#사진-분석-50) | 50 |
| [DB에 없는 제품 찾기](#db에-없는-제품-찾기-8) | 8 |
| [성분표로 직접 등록](#성분표로-직접-등록-13) | 13 |
| [과다 섭취 판단](#과다-섭취-판단-14) | 14 |
| [영양제 리포트](#영양제-리포트-8) | 8 |
| [내 영양제](#내-영양제-28) | 28 |
| [홈](#홈-4) | 4 |
| [복용 알림](#복용-알림-58) | 58 |
| [복용 기록](#복용-기록-5) | 5 |
| [로그인·가입](#로그인가입-40) | 40 |
| [내 정보](#내-정보-21) | 21 |
| [질환](#질환-8) | 8 |
| [공통](#공통-31) | 31 |
| [안 쓰는 코드](#안-쓰는-코드-6) | 6 |

### 사진 분석 (50)

#### `back/analyze/client/AiServerClient.java`

AI 서버(FastAPI)에 사진을 보내 분석 결과와 성분표 글자를 받는다. 서킷 브레이커가 이 호출만 감싼다.

- 연결: AnalyzeService, LabelService가 부른다. 주소는 설정 fastapi.url (운영 /ai/v1/analyze3)
- 주의: 장애는 빈 결과가 아니라 오류로 알린다 (빈 결과는 '영양제 없음'으로 오해된다)

| 이름 | 하는 일 |
|---|---|
| `AiServerClient()` | AI 서버 주소와 응답 크기 한도(4MB)로 HTTP 클라이언트를 만든다 |
| `analyze()` | 사진 한 장을 AI 서버에 보내 상자·글자·후보 이름을 받는다 |
| `readLabel()` | 성분표 사진을 줄 단위로 읽는다 (AI 서버 /ai/v1/ocr). 분석 주소의 마지막 경로만 바꿔 쓴다 |
| `labelUnavailable()` | 성분표 읽기 실패를 분석 실패와 같은 오류로 바꾼다 |
| `unavailable()` | AI 서버 오류를 사용자에게 보여 줄 오류(바쁨·잘못된 사진·연결 불가)로 바꾼다 |

#### `back/analyze/controller/AnalyzeController.java` · 사진 분석, 개인 등록(성분표)

사진 분석과 성분표 읽기 API. 사용자별 요청 제한(토큰 버킷)을 먼저 건다.

- 연결: AnalyzeService, LabelService, RateLimiter. 화면 features/scan, features/label
- 주의: GET /test는 아무 일도 하지 않는 시험용 주소다 (FEATURES.md 문제 목록)

| 이름 | 하는 일 |
|---|---|
| `analyzeTest()` | 아무 일도 하지 않고 성공만 돌려주는 시험용 주소 (`GET /api/v1/analyze/test`) |

#### `back/analyze/dto/FastApiAnalysisResult.java`

AI 서버 응답을 받는 그릇. 상자 좌표, 읽은 글자, 이름 후보와 점수, 단계별 시간.

- 연결: AiServerClient가 채우고 ScanResultService·OcrAnalysisService가 읽는다
- 주의: 바코드·Vision 제품명 칸은 옛 방식(analyze2) 응답용이다

| 이름 | 하는 일 |
|---|---|
| `TextLine` | 읽은 글자 한 줄과 사진 위 위치 (0~1) |
| `candidatesOrEmpty()` | 후보가 없으면 빈 목록을 돌려준다 |

#### `back/analyze/dto/SupplementAnalysisResponse.java` · 사진 분석, DB에 없는 제품 찾기

분석 결과 응답. 찾은 상자마다 후보 제품과 성분(내 섭취량과 합친 주의·위험 상태)을 담는다.

- 연결: ScanResultService, ProductLookupService가 만들고 화면 features/scan·report가 읽는다

#### `back/analyze/service/AnalyzeService.java`

사진 분석의 시작점. AI 서버를 부르고, 새 방식(ONNX) 결과는 ScanResultService로, 옛 방식 결과는 OcrAnalysisService로 정리한다.

- 연결: AnalyzeController, AiServerClient, ScanResultService, OcrAnalysisService

| 이름 | 하는 일 |
|---|---|
| `analyzeSupplement()` | 사진을 분석해 화면용 결과를 만든다. 단계별 시간을 로그로 남긴다 |
| `bytes()` | 업로드 파일을 바이트로 읽는다. 못 읽으면 '잘못된 사진' 오류 |

#### `back/analyze/service/OcrAnalysisService.java` · 사진 분석(옛 방식), 과다 섭취 판단

옛 방식(analyze2) 결과를 정리하고, 성분마다 내 섭취량과 합쳐 주의·위험을 정한다(ingredientsOf).

- 연결: AnalyzeService, ScanResultService, ProductLookupService, OverdoseRepository, UpperLimitService
- 주의: 옛 방식 부분(LLM으로 제품·성분 만들기)은 운영에서 쓰지 않는다. 지금 쓰는 것은 ingredientsOf와 그 아래 계산뿐이다

| 이름 | 하는 일 |
|---|---|
| `ingredientsOf()` | DB에 있는 성분만. 없으면 빈 목록 (지어내지 않는다) |
| `buildIngredientInfoList()` | 성분마다 지금 먹는 양과 더해 주의(식약처 범위)·위험(상한섭취량)을 정한다 |

#### `back/analyze/service/ScanResultService.java`

새 방식(ONNX) AI 서버가 준 후보 이름을 DB 제품과 잇고 성분 상태를 붙인다. 확정은 사용자가 화면에서 한다.

- 연결: AnalyzeService, ProductRepository, OcrAnalysisService.ingredientsOf
- 주의: 이름이 같은 제품이 여럿이면 먼저 등록된 것을 쓴다 (품목제조번호가 없던 데이터)

| 이름 | 하는 일 |
|---|---|
| `toResponse()` | 상자마다 후보를 DB 제품과 이어 화면용 결과를 만든다 |

#### `back/global/common/dto/IntakeTimeResponse.java` · 사진 분석(옛 방식)

LLM이 추천한 복용 시간 응답 그릇.

- 연결: OcrAnalysisService.fetchIntakeTime (옛 방식 전용)

#### `back/global/common/dto/ProductExtractionResponse.java` · 사진 분석(옛 방식)

LLM이 뽑은 제품·성분 응답 그릇. 문자열 함량을 숫자로 바꾸는 도우미가 있다.

- 연결: OcrAnalysisService (옛 방식 전용)

| 이름 | 하는 일 |
|---|---|
| `getValidIngredients()` | 성분 목록을 그대로 돌려준다 |

#### `back/global/common/dto/ProductVerificationResponse.java` · 사진 분석(옛 방식)

LLM이 판단한 '실제 제품인가' 응답 그릇.

- 연결: OcrAnalysisService (옛 방식 전용)

#### `back/global/common/llm/prompt/IntakeTimePrompt.java` · 사진 분석(옛 방식)

제품별 복용 시간을 LLM에게 묻는 프롬프트.

- 연결: OcrAnalysisService (옛 방식 전용)

| 이름 | 하는 일 |
|---|---|
| `build()` | 제품 이름을 넣어 프롬프트를 만든다 |
| `getName()` | 프롬프트 이름 |
| `getDescription()` | 프롬프트 설명 |
| `getRequiredParameters()` | 꼭 필요한 값 (제품 이름) |

#### `back/global/common/llm/prompt/ProductExtractionPrompt.java` · 사진 분석(옛 방식)

제품명으로 성분과 함량을 LLM에게 묻는 프롬프트.

- 연결: OcrAnalysisService (옛 방식 전용)
- 주의: LLM이 함량을 지어낼 수 있다. 새 방식에서는 쓰지 않는다

#### `back/global/common/llm/prompt/ProductVerificationPrompt.java` · 사진 분석(옛 방식)

OCR로 읽은 이름이 실제 제품인지 LLM에게 묻는 프롬프트.

- 연결: OcrAnalysisService (옛 방식 전용)

| 이름 | 하는 일 |
|---|---|
| `build()` | 제품 이름을 넣어 프롬프트를 만든다 |
| `getName()` | 프롬프트 이름 |
| `getDescription()` | 프롬프트 설명 |
| `getRequiredParameters()` | 꼭 필요한 값 (제품 이름) |

#### `back/global/common/llm/prompt/UnitConversionPrompt.java` · 사진 분석(옛 방식)

처음 보는 단위를 LLM에게 환산해 달라고 묻는 프롬프트.

- 연결: LLMUnitConverter (옛 방식 전용)

| 이름 | 하는 일 |
|---|---|
| `build()` | 성분·양·단위를 넣어 프롬프트를 만든다 |
| `getName()` | 프롬프트 이름 |
| `getDescription()` | 프롬프트 설명 |
| `getRequiredParameters()` | 꼭 필요한 값 (성분, 양, 단위) |

#### `back/global/common/unit/ConversionResult.java` · 사진 분석(옛 방식) 단위 환산

단위 환산 결과 (성공 여부, 값, 단위, 어느 변환기가 했는지).

#### `back/global/common/unit/IUConverter.java` · 사진 분석(옛 방식) 단위 환산

비타민 A·D·E의 IU를 μg·mg으로 바꾸는 첫 번째 변환기.

- 연결: UnitConversionConfig의 사슬, OcrAnalysisService
- 주의: 같은 IU 환산표가 LabelParser에도 있다 (FEATURES.md 문제 목록)

| 이름 | 하는 일 |
|---|---|
| `canConvert()` | IU이고 아는 성분이면 맡는다 |
| `convert()` | IU를 환산하고, 못 하면 다음 변환기로 넘긴다 |
| `setNext()` | 다음 변환기를 정한다 |
| `getConverterName()` | 변환기 이름 |
| `getPriority()` | 순서 (가장 먼저) |

#### `back/global/common/unit/LLMUnitConverter.java` · 사진 분석(옛 방식) 단위 환산

앞 변환기가 못 한 단위를 LLM에게 묻는 마지막 변환기.

- 연결: UnitConversionPrompt, LLMServiceFacade
- 주의: LLM이 환산 값을 지어낼 수 있다. 새 방식에서는 쓰지 않는다

| 이름 | 하는 일 |
|---|---|
| `canConvert()` | 무엇이든 맡는다 (마지막 차례) |
| `convert()` | LLM에게 환산을 묻는다 |
| `setNext()` | 다음 변환기를 정한다 |
| `getConverterName()` | 변환기 이름 |
| `getPriority()` | 순서 (가장 나중) |

#### `back/global/common/unit/StandardUnitConverter.java` · 사진 분석(옛 방식) 단위 환산

g·mg·μg 같은 표준 단위끼리 바꾸는 두 번째 변환기.

| 이름 | 하는 일 |
|---|---|
| `canConvert()` | 표준 단위면 맡는다 |
| `convert()` | 표준 단위끼리 환산하고, 못 하면 다음 변환기로 넘긴다 |
| `setNext()` | 다음 변환기를 정한다 |
| `getConverterName()` | 변환기 이름 |
| `getPriority()` | 순서 (IU 다음) |

#### `back/global/common/unit/UnitConversionConfig.java` · 사진 분석(옛 방식) 단위 환산

변환기 셋을 IU → 표준 → LLM 순서로 잇는다.

| 이름 | 하는 일 |
|---|---|
| `unitConverterChain()` | 변환기 사슬의 첫 칸을 빈으로 내놓는다 |

#### `back/global/common/unit/UnitConversionResponse.java` · 사진 분석(옛 방식) 단위 환산

LLM 단위 환산 응답 그릇.

#### `back/global/common/unit/UnitConverter.java` · 사진 분석(옛 방식) 단위 환산

단위 변환기의 모양. 못 하면 다음 변환기로 넘기는 사슬 구조.

#### `front/app/camera/page.tsx`

/camera 화면. 촬영한 사진을 분석 화면으로 넘기고, 고른 제품을 리포트로 보낸다

- 연결: features/camera/components/CaptureStep, features/scan/ScanScreen, features/report/contexts/ReportContext

#### `front/features/camera/components/CaptureStep.tsx`

카메라로 찍거나 앨범 사진을 골라 정사각형으로 맞춘다

- 연결: app/camera/page, common/CameraHeader, common/RatioBox
- 주의: 큰 사진은 줄이고 방향(EXIF)을 바로 세워 넘긴다

| 이름 | 하는 일 |
|---|---|
| `CaptureStep` | 촬영 화면 |
| `startCamera` | 뒤쪽 카메라를 켠다 |
| `stopCamera` | 카메라를 끈다 |
| `handleCapture` | 지금 화면을 사진으로 찍는다 |
| `handleFileChange` | 앨범에서 고른 사진을 읽는다 |

#### `front/features/camera/components/common/ActionButton.tsx` · 사진 분석 (예전 화면)

촬영 화면용 버튼

- 주의: 예전 화면(ResultStep, ReviewStep)에서만 쓴다

| 이름 | 하는 일 |
|---|---|
| `ActionButton` | 촬영 화면 버튼 |

#### `front/features/camera/components/common/CameraHeader.tsx`

촬영 화면 머리 (뒤로, 닫기, 단계)

| 이름 | 하는 일 |
|---|---|
| `CameraHeader` | 촬영 화면 머리 |

#### `front/features/camera/components/common/LoadingOverlay.tsx` · 사진 분석 (예전 화면)

분석 중 가림막

- 주의: 예전 ReviewStep에서만 쓴다

| 이름 | 하는 일 |
|---|---|
| `LoadingOverlay` | 분석 중 가림막 |

#### `front/features/camera/components/common/RatioBox.tsx`

정사각형 사진 틀

| 이름 | 하는 일 |
|---|---|
| `RatioBox` | 정사각형 틀 |

#### `front/features/camera/components/ResultStep.tsx` · 사진 분석 (예전 화면)

예전 분석 결과 화면. 사진 위 상자와 제품 카드를 보여 준다

- 주의: features/camera/index에서만 쓰는데 그 파일을 아무도 쓰지 않는다. 지금은 features/scan이 이 일을 한다

| 이름 | 하는 일 |
|---|---|
| `ResultStep` | 예전 분석 결과 화면 |
| `handleImageLoad` | 사진 크기를 재서 상자 위치를 맞춘다 |
| `onDragEnd` | 결과 카드를 끌어 올리거나 내린다 |

#### `front/features/camera/components/ReviewStep.tsx` · 사진 분석 (예전 화면)

찍은 사진을 확인하는 예전 화면

- 주의: 아무도 쓰지 않는 camera/index에서만 쓴다

| 이름 | 하는 일 |
|---|---|
| `ReviewStep` | 사진 확인 화면 |

#### `front/features/camera/index.tsx` · 사진 분석 (예전 화면)

촬영, 확인, 결과를 잇던 예전 흐름

- 주의: 어디서도 쓰지 않는다. 지금 흐름은 app/camera/page가 맡는다

| 이름 | 하는 일 |
|---|---|
| `CameraFeature` | 예전 촬영 흐름 |
| `handleCapture` | 찍은 사진을 받아 확인 단계로 |
| `handleRetake` | 다시 찍기 |
| `handleConfirm` | 분석을 요청한다 |
| `handleRegister` | 등록했다고 알리고 홈으로 |

#### `front/features/scan/ScanScreen.tsx`

사진을 분석 서버에 보내고, 찾은 제품마다 후보를 고르거나 찾아보게 한 뒤 리포트로 넘긴다

- 연결: scan/types(analyze, lookup), ScanStage, 백엔드 /api/v1/analyze, /api/v1/products/lookup
- 주의: 이 기능의 대표 화면. 후보가 없으면 DB, 식약처, 웹 순서로 찾아본다. 웹에서 찾은 정보는 그렇다고 표시한다

| 이름 | 하는 일 |
|---|---|
| `sec` | 밀리초를 "1.23초"로 |
| `initialPick` | 예전 AI 결과이거나 서버가 유력하다고 본 제품은 미리 골라 둔다 |
| `start` | 분석을 시작한다 |
| `Summary` | 예전 결과 화면의 요약 (찾은 제품, 성분, 주의 성분) |
| `SummaryStat` | 요약 숫자 한 칸 |
| `Picker` | 확실하지 않을 때만 사람이 고른다. 고르지 않은 제품은 리포트에 넣지 않는다. |
| `fetchResult` | 검색어로 제품을 찾아본다 |
| `run` | 두 글자 이상이면 찾아본다 |

#### `front/features/scan/ScanStage.tsx`

사진 위에 찾은 제품 상자와 분석 단계를 그린다

| 이름 | 하는 일 |
|---|---|
| `ScanStage` | 서버가 돌려준 실제 탐지 상자와 글자 위치를 사진 위에 순서대로 그린다 |
| `dim` | 고르지 않은 상자는 흐리게 |
| `usePhases` | 단계를 차례로 보여 준다. 움직임을 줄이도록 설정한 사람에게는 바로 결과를 보인다. |

#### `front/features/scan/types.ts`

분석·찾아보기·등록 API와 응답을 화면 모양으로 바꾸기

- 연결: POST /api/v1/analyze, POST /api/v1/products/lookup, POST /api/v1/products/user

| 이름 | 하는 일 |
|---|---|
| `isBox` | 상자 좌표가 네 개인지 |
| `analyze` | 사진을 분석 서버에 보낸다 |
| `register` | 고른 제품을 알림 시간과 함께 등록한다 |
| `guessQuery` | 사진에서 읽은 글자 중 가장 크게 쓰인 두 줄 (제품명일 가능성이 크다) |
| `height` | 글자 줄의 높이 |
| `lookup` | DB에 없는 제품 찾기: 우리 DB → 식약처 실시간 조회 → 인터넷 검색 |

#### `ai/app/admission.py` · 사진 분석 (AI 서버, 운영)

동시에 분석하는 수를 정하고 넘치면 짧게 줄 세우거나 바로 503으로 돌려보낸다

- 연결: main_onnx

| 이름 | 하는 일 |
|---|---|
| `Overloaded` | 받을 수 없을 만큼 몰렸다는 뜻 |
| `AdmissionGate` | 동시 처리 수와 줄 길이를 지키는 문 |
| `__init__()` | 동시 처리 수, 줄 길이, 기다릴 시간을 정한다 |
| `enter()` | 자리가 나면 들어가고, 줄이 차거나 오래 기다리면 Overloaded |

#### `ai/app/api/endpoints.py` · 사진 분석 (AI 서버, 예전 방식)

예전 서버의 /ai/v1/analyze, /ai/v1/analyze2

- 연결: main.py, services/analysis_service, vision_service, llm_service

| 이름 | 하는 일 |
|---|---|
| `make_json_serializable()` | NumPy 타입 등을 JSON 직렬화 가능한 타입으로 변환 |
| `analyze_supplement()` | YOLO로 병을 찾고 PaddleOCR로 읽는다 (`POST /analyze`) |

#### `ai/app/main_onnx.py` · 사진 분석 (AI 서버, 운영)

운영 AI 서버의 시작점. /ai/v1/analyze3(병 찾기, 글자 읽기, 제품 이름 맞추기)와 /ai/v1/ocr(성분표 읽기)

- 연결: scan/onnx_pipeline, admission, onnx.Dockerfile, 백엔드 AiServerClient
- 주의: 이 기능의 대표 파일. 동시 처리 수·줄 길이는 ANALYZE_WORKERS, ANALYZE_QUEUE, ANALYZE_WAIT_SECONDS로 정한다. /metrics와 트레이싱(observability)은 이 서버에 붙어 있지 않다

| 이름 | 하는 일 |
|---|---|
| `live()` | 살아 있는지 (컨테이너 상태 확인용) (`GET /live`) |
| `ready()` | 모델이 준비됐는지와 지금 처리 중인 수, 거절한 수 (`GET /ready`) |
| `read_upload()` | 올린 사진을 10MB까지만 읽는다 |
| `ocr()` | DB에 없는 제품의 성분표 사진을 줄 단위로 읽는다. 성분 이름·함량 해석은 백엔드가 성분 사전으로 한다. (`POST /ai/v1/ocr`) |
| `analyze3()` | 사진 한 장에서 영양제 병을 찾고 제품 이름 후보를 돌려준다 (`POST /ai/v1/analyze3`) |

#### `ai/app/main.py` · 사진 분석 (AI 서버, 예전 방식)

예전 AI 서버의 시작점. /ai/v1/analyze(YOLO+PaddleOCR), /ai/v1/analyze2(Google Vision+Gemini), 시험 화면 /test, /test2

- 연결: api/endpoints, services/*, observability, Dockerfile
- 주의: 운영은 main_onnx로 바꿨다 (2026-11-29). 되돌릴 때만 쓴다.

| 이름 | 하는 일 |
|---|---|
| `periodic_cleanup()` | 30분마다 오래된 이미지를 정리하는 백그라운드 루프 |
| `startup_event()` | 서버 시작 시 실행되는 로직 |
| `read_root()` | 서버 상태 확인용 루트 엔드포인트 (`GET /`) |

#### `ai/app/observability.py` · 사진 분석 (AI 서버, 예전 방식)

/metrics(Prometheus)와 트레이싱(OpenTelemetry)을 붙인다

- 연결: main.py만 부른다
- 주의: 운영 서버(main_onnx)에는 붙어 있지 않다

| 이름 | 하는 일 |
|---|---|
| `setup_observability()` | 메트릭을 켜고, 주소가 있으면 트레이싱도 켠다 |

#### `ai/app/scan/__init__.py` · 사진 분석 (AI 서버, 운영)

운영 분석기 패키지 (onnx_pipeline, product_matcher)

#### `ai/app/scan/onnx_pipeline.py` · 사진 분석 (AI 서버, 운영)

YOLO(ONNX)로 병을 찾고 RapidOCR로 글자를 읽어 제품 이름 후보를 만든다

- 연결: main_onnx, product_matcher, model/Version3.onnx
- 주의: 점수 기준(MIN_CANDIDATE_SCORE, CONFIRM_SCORE, CONFIRM_MARGIN)이 코드에 박혀 있다

| 이름 | 하는 일 |
|---|---|
| `InvalidImage` | 사진이 아니거나 읽을 수 없는 파일 |
| `usable()` | 점수가 기준을 넘는 후보만 남긴다 |
| `confirmed_name()` | 1등이 충분히 높고 2등과 차이가 나면 그 이름, 아니면 빈 글자 |
| `decode()` | 파일 이름이나 Content-Type이 아니라 실제 내용으로 형식을 판단한다. |
| `group_rows()` | 글자 조각을 같은 높이끼리 묶어 한 줄로 만든다. |
| `OnnxPipeline` | 병 찾기, 글자 읽기, 이름 맞추기를 묶은 분석기 |
| `__init__()` | YOLO, OCR, 제품 이름 목록을 올린다 |
| `warm_up()` | 첫 사용자가 느린 요청을 겪지 않도록 실제 연산을 한 번 돌려 둔다. |
| `_detect()` | 640 크기로 맞춰 병 상자를 찾는다 (겹치는 상자는 하나로) |
| `_ocr()` | 글자 줄과 자신감, 글자 높이를 읽는다 |
| `_quality()` | 잘 읽힌 글자가 얼마나 되는지 점수 |
| `_read()` | 똑바로 읽어 보고, 거의 못 읽었을 때만 옆으로 돌려 다시 읽는다. |
| `_unrotate()` | 돌려서 읽은 좌표를 원래 사진 좌표로 |
| `read_label()` | 성분표(영양·기능정보) 사진 전체를 읽어 줄 단위로 돌려준다. 병 찾기는 하지 않는다. |
| `analyze()` | 사진 한 장을 분석해 병마다 후보와 걸린 시간을 돌려준다 |
| `add()` | 병 하나의 결과를 붙인다 |

#### `ai/app/scan/product_matcher.py` · 사진 분석 (AI 서버, 운영)

읽은 글자를 식약처 제품 이름 목록과 견주어 후보를 고른다

- 연결: onnx_pipeline, data/product_names.txt.gz
- 주의: 제품 이름 목록은 이미지를 만들 때 함께 들어간다. 새 제품이 생기면 목록을 다시 만들어야 한다

| 이름 | 하는 일 |
|---|---|
| `Line` | 읽은 글자 한 줄 (글자, 자신감, 높이) |
| `normalize()` | 소문자로 바꾸고 숫자·영문·한글만 남긴다 |
| `grams()` | 두 글자 조각 모음 |
| `__init__()` | 이름마다 두 글자 조각 색인과 무게(드문 조각일수록 크게)를 만든다 |
| `load()` | gzip 이름 목록에서 색인을 만든다 |
| `match()` | 글자 줄들로 점수가 높은 이름 몇 개를 고른다 (큰 글씨일수록 무겁게) |

#### `ai/app/services/__init__.py` · 사진 분석 (AI 서버, 예전 방식)

예전 분석 서비스 모음

#### `ai/app/services/analysis_service.py` · 사진 분석 (AI 서버, 예전 방식)

사진 전처리, YOLO, OCR을 이어 붙인 예전 분석 순서

- 연결: yolo_service, ocr_service, utils

| 이름 | 하는 일 |
|---|---|
| `analyze_supplement()` | 사진 한 장을 예전 순서대로 분석한다 |
| `analyze_image()` | 예전 이름을 위한 같은 함수 |

#### `ai/app/services/llm_service.py` · 사진 분석 (AI 서버, 예전 방식)

읽은 글자에서 Gemini로 제품 이름을 뽑는다

- 연결: api/endpoints(analyze2)
- 주의: GEMINI_API_KEY가 필요하다. 모델 이름이 코드에 박혀 있다

#### `ai/app/services/ocr_service.py` · 사진 분석 (AI 서버, 예전 방식)

PaddleOCR(PP-OCRv5)로 글자를 읽고 줄로 묶는다

- 연결: analysis_service

#### `ai/app/services/vision_service.py` · 사진 분석 (AI 서버, 예전 방식)

Google Cloud Vision으로 병을 찾고 잘라 글자를 읽는다

- 연결: api/endpoints, main.py(analyze2)
- 주의: Google 서비스 계정 키가 필요하다

| 이름 | 하는 일 |
|---|---|
| `get_vision_client()` | Vision API 클라이언트 반환 (싱글톤 패턴과 유사하게 사용) |
| `get_height()` | 글자 상자의 높이 |
| `calculate_iou()` | 두 바운딩 박스의 IoU(Intersection over Union)를 계산합니다. |

#### `ai/app/services/yolo_service.py` · 사진 분석 (AI 서버, 예전 방식)

ultralytics YOLO(.pt)로 병을 찾는다

- 연결: analysis_service

| 이름 | 하는 일 |
|---|---|
| `detect_supplements()` | 사진에서 병 상자를 찾는다 |

#### `ai/app/utils.py` · 사진 분석 (AI 서버, 예전 방식)

사진 회전·크기 맞추기와 저장한 사진 정리

- 연결: analysis_service, main.py

#### `ai/tests/test_onnx_server.py` · 사진 분석 (AI 서버, 운영) · 시험

이름 맞추기, 파일 확인, 몰릴 때 거절, 줄 묶기를 시험한다

- 연결: app/scan/*, app/admission

#### `ai/tools/export_onnx.py` · 사진 분석 (AI 서버, 운영)

YOLO 모델(.pt)을 ONNX로 바꾼다

### DB에 없는 제품 찾기 (8)

#### `back/product/lookup/FoodSafetyClient.java`

식품안전나라 Open API(C003)에 제품명으로 묻는다. 키가 없거나 실패하면 빈 목록.

- 연결: ProductLookupService. 설정 foodsafety.api-key
- 주의: API 주소가 코드에 있다. 키가 들어간 주소는 로그에 남기지 않는다

| 이름 | 하는 일 |
|---|---|
| `FoodSafetyClient()` | 인증키를 받는다 |
| `enabled()` | 키가 있는지 |
| `searchByName()` | 제품명 부분 일치로 10개까지 찾는다 |

#### `back/product/lookup/ProductLookupService.java`

우리 DB → 식약처 실시간 조회 → 인터넷 검색 순서로 찾는다. 찾은 제품은 출처를 붙여 저장한다.

- 연결: ProductController /lookup, FoodSafetyClient, WebProductSearcher, StdrParser, LabelParser
- 주의: 같은 제품 기준(숫자 일치, 글자 80%)을 바꾸면 WebLookupTest를 함께 고친다

| 이름 | 하는 일 |
|---|---|
| `lookup()` | 세 단계로 찾아 후보와 안내 문구를 돌려준다 |
| `saveMfds()` | 식약처에서 찾은 제품을 성분과 함께 저장한다 (같은 품목제조번호가 있으면 그것을 쓴다) |
| `saveWeb()` | 인터넷에서 찾은 제품을 출처와 함께 저장한다 |
| `addIngredients()` | 성분 줄을 하루 양 배수만큼 곱해 붙인다 |
| `toCandidates()` | 제품을 화면용 후보로 바꾼다 (내 섭취량과 합친 성분 상태 포함) |
| `parser()` | 성분 사전으로 해석기를 만든다 |
| `isStale()` | 가져온 지 90일이 지났는지 |

#### `back/product/lookup/StdrParser.java`

식약처 기준·규격에서 성분 표시량을 뽑고, 섭취 방법으로 하루 양 배수를 계산한다.

- 연결: ProductLookupService.saveMfds
- 주의: 배수는 2·3·4배로 딱 떨어질 때만 쓴다

| 이름 | 하는 일 |
|---|---|
| `parse()` | 기준·규격 줄을 '칼슘 285.9mg' 꼴로 뽑고 하루 양 배수를 정한다 |
| `dailyFactor()` | 기준량 대비 하루 양의 배수. 확실하지 않으면 1 |
| `mg()` | 숫자와 단위를 mg로 바꾼다 |

#### `back/product/lookup/WebClients.java`

NAVER API HUB 웹문서 검색과 페이지 글자 가져오기. robots.txt가 막지 않는 곳만 가져온다.

- 연결: WebProductSearcher. 설정 naver.client-id/secret

| 이름 | 하는 일 |
|---|---|
| `WebClients()` | API HUB 키를 받는다 |
| `enabled()` | 키가 있는지 |
| `searchWeb()` | NAVER API HUB 웹문서 검색 (네이버 쇼핑 검색 API는 2026-07-31 종료) |
| `fetchLines()` | 페이지를 줄 단위 글자로. robots.txt가 막거나 실패하면 빈 목록 |
| `htmlToLines()` | HTML을 줄 단위 글자로 바꾼다 (스크립트·스타일 제거) |
| `robotsAllows()` | 아주 단순한 robots.txt 확인: User-agent: * 의 Disallow 접두어만 본다 |
| `parseRobots()` | robots.txt에서 모든 봇 대상 금지 경로를 뽑는다 |
| `plain()` | 검색 결과의 태그와 HTML 기호를 지운다 |

#### `back/product/lookup/WebIngredientPrompt.java`

페이지 글자에서 성분 행만 골라 나누게 하는 AI 프롬프트. 결과는 원문 대조로 다시 확인한다.

- 연결: WebProductSearcher.readIngredients

| 이름 | 하는 일 |
|---|---|
| `build()` | 제품명과 페이지 글자를 넣어 프롬프트를 만든다 |
| `getName()` | 프롬프트 이름 |

#### `back/product/lookup/WebProductSearcher.java`

인터넷에서 같은 제품을 찾아 성분과 함량을 읽는다. 페이지를 못 가져오면 검색 결과 제목·설명에서 읽는다.

- 연결: ProductLookupService, WebClients, LabelParser, LLMServiceFacade
- 주의: 봇 확인은 우회하지 않는다. 블로그·카페·위키·수집 금지 사이트는 함량 출처로 쓰지 않는다

| 이름 | 하는 일 |
|---|---|
| `of()` | 함량의 출처로 쓰지 않는 곳: 약관상 수집 금지, 가격 비교, 위키, 블로그·카페, 검색 결과 페이지 |
| `enabled()` | 검색 키가 있는지 |
| `find()` | 같은 제품 페이지를 골라 성분을 읽는다. 두 곳이 같은 값이면 신뢰 높음 |
| `readText()` | 제목·설명 한 덩어리를 쉼표·괄호로 나눠, 앞의 브랜드 낱말을 하나씩 떼며 성분 사전으로 읽는다 |
| `host()` | 주소에서 사이트 이름만 |
| `readIngredients()` | 규칙으로 먼저 읽고, 못 읽으면 AI로 행을 나눈 뒤 원문에 있는 줄만 받는다 |
| `section()` | 성분표 표지어 근처만 (없으면 앞부분) |
| `skipped()` | 함량 출처로 쓰지 않는 사이트인지 |
| `agreeing()` | 두 결과에서 같은 성분·함량 개수 |
| `NameMatch` | 제품명 비교 (글자 두 개씩 겹치는 정도) |
| `NameMatch()` | 만들지 않는 도우미 클래스 |
| `score()` | 제품명 글자가 제목에 얼마나 들었나 (0~1) |
| `numbersAgree()` | 제품명에 숫자(함량, 개수)가 있으면 제목에도 있어야 한다 (메가도스C 3000 vs 1000 구분) |
| `bigrams()` | 글자를 두 개씩 끊은 집합 |

#### `back-test/product/lookup/StdrParserTest.java` · DB에 없는 제품 찾기 — 시험

식약처 기준·규격 해석과 하루 양 배수.

#### `back-test/product/lookup/WebLookupTest.java` · DB에 없는 제품 찾기 — 시험

같은 제품 판단, 쓰지 않는 사이트, robots.txt, HTML 줄 바꾸기, 판매처 제목 읽기.

### 성분표로 직접 등록 (13)

#### `back/analyze/dto/LabelOcrResult.java` · 개인 등록(성분표)

AI 서버 /ai/v1/ocr 응답. 성분표 사진을 위에서 아래로 읽은 줄.

- 연결: AiServerClient.readLabel

#### `back/analyze/dto/LabelParseResponse.java` · 개인 등록(성분표)

성분표를 해석한 결과. 맞춘 성분, 사전에 없어 넣지 않은 줄, 읽은 줄 전체.

- 연결: LabelService가 만들고 화면 features/label이 보여 준다

#### `back/analyze/label/LabelParser.java` · 개인 등록(성분표), DB에 없는 제품 찾기

성분표 한 줄('비타민C 1,000mg')을 성분 사전에 맞춰 성분·함량·단위로 바꾼다. LLM을 쓰지 않는다.

- 연결: LabelService, StdrParser 결과, WebProductSearcher가 쓴다. 별칭은 IngredientNameNormalizer
- 주의: IU 환산표가 여기와 global/common/unit/IUConverter 두 곳에 있다 (FEATURES.md 문제 목록)

| 이름 | 하는 일 |
|---|---|
| `Entry` | 사전 한 항목: DB 성분 id, 이름, 기준 단위 |
| `Item` | 해석 결과 한 줄 |
| `LabelParser()` | 성분 사전과 기존 별칭 표로 찾기 키를 만든다 (긴 키부터) |
| `parse()` | 줄마다 숫자와 단위를 찾고 그 앞을 성분 이름으로 맞춘다. 사전에 없으면 따로 모은다 |
| `find()` | 이름 부분과 정확히 같은 키, 없으면 앞부분이 맞는 가장 긴 키(3글자 이상). 짧은 별칭("인", "b1")이 다른 낱말 속에서 걸리지 않게 한다 |
| `unit()` | 단위 표기를 하나로 맞춘다 (㎎ → mg, ㎍·mcg → μg) |
| `convert()` | 라벨 단위를 성분의 기준 단위로 바꾼다 (g·mg·μg, 비타민 A·D·E의 IU) |
| `factor()` | μg 기준 배수 |

#### `back/analyze/label/LabelService.java` · 개인 등록(성분표)

성분표 사진을 AI 서버로 읽고 성분 사전으로 해석한다. 저장하지 않는다.

- 연결: AnalyzeController /label, AiServerClient, LabelParser

| 이름 | 하는 일 |
|---|---|
| `read()` | 성분표 사진 한 장을 읽어 성분 후보와 넣지 않은 줄을 돌려준다 |

#### `back/product/dto/RegisterCustomProductRequest.java` · 개인 등록(성분표)

성분표로 확인한 성분과 함께 등록하는 요청. 성분 60개까지, 함량은 0보다 커야 한다.

- 연결: UserProductService.registerCustomProduct

#### `back/product/entity/UnknownProductReport.java` · 개인 등록(성분표)

DB에 없어 직접 등록한 제품 이름 기록(unknown_product_report). 사용자 정보는 남기지 않는다.

#### `back/product/entity/UserProductIngredient.java` · 개인 등록(성분표)

DB에 없는 제품의 성분(user_product_ingredient). 그 사용자 제품에만 붙는다.

| 이름 | 하는 일 |
|---|---|
| `of()` | 성분 한 줄을 만든다 (단위는 성분 기준 단위) |

#### `back/product/repository/UnknownProductReportRepository.java` · 개인 등록(성분표)

못 찾은 제품 기록 저장.

#### `back/product/repository/UserProductIngredientRepository.java` · 개인 등록(성분표)

내 제품 성분 조회와 지우기.

#### `back-test/analyze/label/LabelParserTest.java` · 개인 등록(성분표) — 시험

성분표 줄 해석 (별칭, 단위 환산, 한 글자 별칭, 안내 줄 제외).

#### `front/app/my-supplements/label/page.tsx` · 성분표 등록

/my-supplements/label 화면

- 연결: features/label/LabelRegisterScreen

| 이름 | 하는 일 |
|---|---|
| `LabelRegisterPage` | 성분표 등록 화면 |

#### `front/features/label/api.ts` · 성분표 등록

성분표 읽기와 직접 만든 제품 등록 API

- 연결: POST /api/v1/analyze/label, POST /api/v1/products/user/custom

| 이름 | 하는 일 |
|---|---|
| `fail` | 서버 오류 메시지를 꺼내 던진다 |
| `readLabel` | 성분표 사진을 읽는다 |
| `registerCustom` | 직접 만든 제품을 등록하고 번호를 받는다 |

#### `front/features/label/LabelRegisterScreen.tsx` · 성분표 등록

DB에 없는 영양제를 성분표 사진으로 읽어 성분과 양을 고친 뒤 등록한다

- 연결: features/label/api, 백엔드 LabelController·ProductController(/user/custom)
- 주의: 이 기능의 대표 화면. 읽은 값은 사람이 확인해야 한다

| 이름 | 하는 일 |
|---|---|
| `fmt` | 양을 보기 좋게 |
| `read` | 사진을 보내 성분표를 읽는다 |
| `save` | 이름·성분을 확인하고 등록한다 |
| `setAmount` | 성분 양을 고친다 |
| `remove` | 성분 한 줄을 뺀다 |

### 과다 섭취 판단 (14)

#### `back/analyze/controller/OverdoseController.java`

내 영양제 전체의 성분별 하루 섭취량과 주의·위험 여부를 돌려준다. 새 제품을 더했을 때도 미리 계산한다.

- 연결: OverdoseCheckService. 로그인한 사람 것만 본다 (PR #12)

#### `back/analyze/dto/IngredientOverdoseResult.java`

성분 하나의 하루 섭취량, 식약처 범위, 상한섭취량, 주의·위험 여부.

- 연결: OverdoseCheckService가 만든다

#### `back/analyze/dto/IngredientSummary.java`

성분별로 더한 하루 섭취량과 범위. DB 조회 결과를 그대로 담는다.

- 연결: OverdoseRepository 쿼리가 만든다

#### `back/analyze/dto/OverdoseCheckResponse.java`

과다 섭취 API 응답. 주의·위험 개수와 성분별 결과.

- 연결: OverdoseCheckService

#### `back/analyze/dto/SimulationProductRequest.java`

새 제품을 더했을 때 미리 계산하는 요청 (제품 번호, 하루 횟수).

- 연결: OverdoseController /simulate

#### `back/analyze/repository/OverdoseRepository.java`

내 영양제의 성분별 하루 섭취량을 DB에서 더한다. 공용 제품 성분과 개인 등록 성분을 합친다.

- 연결: OverdoseCheckService, OcrAnalysisService
- 주의: 단위가 성분 기준 단위와 다른 줄은 더하지 않는다 (PR #22)

| 이름 | 하는 일 |
|---|---|
| `findIngredientsByProductId()` | 제품 하나의 성분을 하루 횟수만큼 곱해 돌려준다 (미리 계산용) |

#### `back/analyze/service/OverdoseCheckService.java`

내 영양제 전체의 성분별 하루 섭취량을 두 기준과 비교한다. 식약처 범위를 넘으면 주의, 상한섭취량을 넘으면 위험.

- 연결: OverdoseController, OverdoseRepository, UpperLimitService

| 이름 | 하는 일 |
|---|---|
| `checkOverdose()` | 지금 먹는 영양제만으로 성분별 결과를 만든다 |
| `checkOverdoseWithaddProduct()` | 새 제품을 더했을 때의 결과를 미리 계산한다 |
| `buildOverdoseResponse()` | 성분마다 범위·상한과 비교해 주의·위험 개수를 센다 |

#### `back/ingredient/entity/Ingredient.java`

성분 사전(ingredient). 이름, 기준 단위, 식약처 고시 하루 섭취량 범위(주의 기준).

- 연결: ProductIngredient, UserProductIngredient, IntakeUpperLimit
- 주의: 같은 성분이 여러 이름으로 있고 묶음 행이 105개다 (docs/plan/INGREDIENT_NORMALIZATION_PLAN.md)

#### `back/ingredient/entity/IntakeUpperLimit.java`

상한섭취량(intake_upper_limit). 성별·나이 구간마다 값이 다르다 (위험 기준).

- 연결: UpperLimitService. 데이터는 운영 DB에 직접 넣는다

| 이름 | 하는 일 |
|---|---|
| `of()` | 상한섭취량 한 줄을 만든다 (시험용) |

#### `back/ingredient/repository/IngredientRepository.java`

성분 사전 조회 (이름, 부분 일치).

#### `back/ingredient/repository/IntakeUpperLimitRepository.java`

상한섭취량 전체를 성분과 함께 읽는다.

#### `back/ingredient/service/UpperLimitService.java`

사용자 성별·나이대에 맞는 상한섭취량을 고른다. 여러 구간에 걸치면 낮은 값, 모르면 성인 최저값.

- 연결: OcrAnalysisService, OverdoseCheckService

| 이름 | 하는 일 |
|---|---|
| `forUser()` | 성분 ID → 상한섭취량 (성분 기준 단위). 상한이 없는 성분은 들어 있지 않다 |
| `pick()` | 성별·나이에 맞는 줄만 골라 성분마다 가장 낮은 값을 남긴다 |
| `ageRange()` | 10년 단위 나이 → [시작, 끝]. 모르면 성인 전체 |

#### `back/ingredient/util/IngredientNameNormalizer.java` · 과다 섭취 판단, 개인 등록(성분표)

성분 별칭 표(티아민 → 비타민 B1 등)로 성분 이름을 하나로 맞춘다.

- 연결: LabelParser, OcrAnalysisService(옛 방식)
- 주의: 별칭 표의 기준 이름 77개 중 54개가 DB 성분 이름과 다르다 (비타민 B3 vs 나이아신). 성분 이름 통일 설계 참고

| 이름 | 하는 일 |
|---|---|
| `aliases()` | 룩업 키(소문자·공백 제거) → 표준 성분명. 성분표 해석에서 별칭을 쓰기 위해 연다 |

#### `back-test/ingredient/service/UpperLimitServiceTest.java` · 과다 섭취 판단 — 시험

성별·나이에 맞는 상한섭취량 고르기.

### 영양제 리포트 (8)

#### `front/app/report/page.tsx`

/report 화면. 고른 제품의 성분을 합쳐 권장량·상한과 견주고, 알림 시간을 정해 한꺼번에 등록한다

- 연결: ReportContext(고른 제품), features/scan/types.register, POST /api/v1/products/user
- 주의: 넘어온 제품이 없으면 촬영 화면으로 돌려보낸다

| 이름 | 하는 일 |
|---|---|
| `num` | 글자 숫자를 숫자로 (없으면 0) |
| `fmt` | 양을 보기 좋게 (소수 둘째 자리까지) |
| `leave` | 리포트를 비우고 다른 화면으로 간다 |
| `registerAll` | 고른 제품을 모두 내 영양제로 등록한다 |
| `setTime` | 알림 시간·끼니를 바꾼다 |
| `IngredientRow` | 이미 먹는 양과 이번에 더해지는 양을 한 막대로 보여 준다 |
| `pct` | 막대 길이를 % 로 (100% 넘지 않게) |

#### `front/features/report/components/ComparisonSection.tsx` · 영양제 리포트 (예전)

권장량 비교 칸

- 주의: 어디서도 쓰지 않는다. 지금 리포트는 app/report/page 한 파일이다

| 이름 | 하는 일 |
|---|---|
| `ComparisonSection` | 권장량 비교 |

#### `front/features/report/components/IngredientSection.tsx` · 영양제 리포트 (예전)

성분 목록 칸

- 주의: 어디서도 쓰지 않는다

| 이름 | 하는 일 |
|---|---|
| `IngredientSection` | 성분 목록 |

#### `front/features/report/components/ProductSection.tsx` · 영양제 리포트 (예전)

제품 목록 칸

- 주의: 어디서도 쓰지 않는다

| 이름 | 하는 일 |
|---|---|
| `ProductSection` | 제품 목록 |

#### `front/features/report/components/RecommendationSection.tsx` · 영양제 리포트 (예전)

함께 먹을 때 주의, 복용량 안내 칸

- 주의: 어디서도 쓰지 않는다

| 이름 | 하는 일 |
|---|---|
| `RecommendationSection` | 주의와 안내 |

#### `front/features/report/components/RegisterConfirmModal.tsx` · 영양제 리포트 (예전)

등록 확인 창

- 주의: 어디서도 쓰지 않는다

| 이름 | 하는 일 |
|---|---|
| `RegisterConfirmModal` | 등록 확인 창 |

#### `front/features/report/components/ReportHeader.tsx` · 영양제 리포트 (예전)

리포트 머리

- 주의: 어디서도 쓰지 않는다

| 이름 | 하는 일 |
|---|---|
| `ReportHeader` | 리포트 머리 |

#### `front/features/report/contexts/ReportContext.tsx`

분석 화면에서 고른 제품을 리포트 화면에 넘긴다

- 연결: app/camera/page(넣기), app/report/page(읽기)
- 주의: 새로 고침하면 사라진다

| 이름 | 하는 일 |
|---|---|
| `ReportProvider` | 고른 제품 상태를 나눠 준다 |
| `clearReportData` | 고른 제품을 비운다 |
| `useReportContext` | 고른 제품을 읽는 훅 |

### 내 영양제 (28)

#### `back/facade/userProductNotification/UserProductNotificationService.java` · 내 영양제, 복용 알림

영양제 등록과 알림 만들기를 한 번에 한다 (DB 제품, 이름만, 성분표와 함께).

- 연결: ProductController, UserProductService, NotificationService

| 이름 | 하는 일 |
|---|---|
| `registerUserProductSelf()` | 이름만으로 영양제를 등록한다 (성분 없음) |
| `registerNotification()` | 이름으로 등록한 영양제에 알림을 만든다 |
| `registerCustomProduct()` | DB에 없는 제품: 성분과 함께 등록하고, 시간이 있으면 알림도 만든다 |
| `registerUserProductWithNotification()` | DB 제품을 등록하고, 시간이 있으면 알림도 만든다 |

#### `back/product/controller/ProductController.java` · 내 영양제, DB에 없는 제품 찾기, 개인 등록(성분표)

제품 검색·상세, 내 영양제 목록·등록·삭제, DB에 없는 제품 찾기 API.

- 연결: ProductService, UserProductService, UserProductNotificationService, ProductLookupService, RateLimiter. 화면 features/my-supplements, scan, label
- 주의: GET /search는 결과 개수 제한이 없고 성분까지 함께 읽는다 (FEATURES.md 문제 목록)

| 이름 | 하는 일 |
|---|---|
| `registerUserProductSelf()` | 이름과 시간만으로 영양제를 등록하고 알림을 만든다 (성분 없음) (`POST /api/v1/products/user/self`) |
| `changeIcon()` | 내 영양제 아이콘 모양 바꾸기 {"icon": "EYE"} (`PATCH /api/v1/products/user/{userProductId}/icon`) |

#### `back/product/dto/ProductDetailResponse.java`

제품 상세 응답 (기능성, 섭취 방법, 주의 사항, 성분).

#### `back/product/dto/ProductIngredientResponse.java`

제품 성분 한 줄 (성분, 함량, 단위).

#### `back/product/dto/ProductSearchResponse.java`

제품 검색 결과 한 줄.

#### `back/product/dto/RegisterUserProductRequest.java`

DB 제품을 내 영양제로 등록하는 요청 (제품 번호, 이름, 하루 횟수, 복용 시각).

#### `back/product/dto/RegisterUserProductSelfRequest.java`

이름만으로 등록하는 요청 (이름, 식전후, 시각).

#### `back/product/dto/UserProductResponse.java`

내 영양제 한 줄과 성분, 성분 출처(DB·LABEL).

| 이름 | 하는 일 |
|---|---|
| `UserProductResponse()` | 쿼리 결과로 한 줄을 만든다 (성분은 나중에 채움) |
| `setIngredients()` | 성분을 채운다 |
| `setIngredientSource()` | 성분 출처를 정한다 (DB, LABEL) |

#### `back/product/entity/Product.java` · 내 영양제, DB에 없는 제품 찾기

제품 표(product). 식약처 데이터 39,794개 + 식약처 실시간 조회·인터넷 검색으로 찾은 제품(출처 칸으로 구분).

- 연결: ProductIngredient, UserProduct, ProductLookupService
- 주의: 이름에 고유 조건이 없다. 처음 넣은 제품은 품목제조번호가 없다

| 이름 | 하는 일 |
|---|---|
| `Product()` | 제품을 만든다 (이름, 기능성, 섭취 방법, 주의 사항) |
| `found()` | 식약처 실시간 조회나 인터넷 검색으로 찾은 제품 |
| `isFromWeb()` | 인터넷 검색 정보를 나중에 식약처 공식 정보로 바꿀 때 |
| `getName()` | 제품명 |

#### `back/product/entity/ProductIngredient.java` · 내 영양제, 과다 섭취 판단

제품별 성분과 하루 함량(product_ingredient).

- 주의: 단위가 성분 기준 단위와 다른 줄(%, 무게로 적힌 균 수 등)은 계산에서 빠진다 (PR #22)

| 이름 | 하는 일 |
|---|---|
| `ProductIngredient()` | 제품 성분 한 줄을 만든다 |

#### `back/product/entity/SupplementIcon.java`

내 영양제 아이콘으로 고를 수 있는 모양 9가지. 색은 하나로 두고 모양으로 구분한다.

- 연결: UserProduct.icon, PATCH /api/v1/products/user/{id}/icon, 화면 features/my-supplements/icons.ts
- 주의: 화면의 아이콘 목록(icons.ts)과 이름을 맞춘다. 고르지 않았으면 비워 두고 화면이 이름으로 짐작한다

| 이름 | 하는 일 |
|---|---|
| `from()` | 글자를 아이콘으로 바꾼다. 없는 이름이면 null |

#### `back/product/entity/UserProduct.java`

내 영양제 표(user_product). DB 제품을 가리키거나(product_id), 직접 등록이면 비어 있다.

- 연결: Notification, UserProductIngredient, IntakeRecord(표만 있음), SupplementIcon
- 주의: active를 '복용 중'과 '오늘 먹음' 두 뜻으로 쓴다 (FEATURES.md 문제 목록)

| 이름 | 하는 일 |
|---|---|
| `create()` | DB 제품으로 내 영양제를 만든다 |
| `create()` | 이름만으로 내 영양제를 만든다 |
| `changeIcon()` | 아이콘 모양을 바꾼다 |

#### `back/product/repository/ProductIngredientRepository.java`

여러 제품의 성분을 한 번에 읽는다.

#### `back/product/repository/ProductRepository.java` · 내 영양제, 사진 분석, DB에 없는 제품 찾기

제품 조회 (이름 그대로, 이름이 들어간 것, 여러 이름, 품목제조번호). 성분까지 함께 읽는다.

#### `back/product/repository/UserProductRepository.java`

내 영양제 조회 (목록, 이름 중복 확인).

#### `back/product/service/ProductIngredientService.java`

여러 제품의 성분을 한 번에 돌려준다.

| 이름 | 하는 일 |
|---|---|
| `findIngredientsByProductIds()` | 제품 번호들의 성분 전부 |

#### `back/product/service/ProductService.java`

제품 검색과 상세 조회.

- 연결: ProductController, UserProductService

#### `back/product/service/UserProductService.java` · 내 영양제, 개인 등록(성분표)

내 영양제 목록(성분 포함)·등록·삭제. DB에 없는 제품은 성분과 함께 등록한다.

- 연결: ProductController, UserProductNotificationService, UserService, IntakeService

| 이름 | 하는 일 |
|---|---|
| `changeIcon()` | 내 영양제의 아이콘 모양을 바꾼다. 본인 것만, 정해진 9가지만 |
| `findByUserIdAndNickname()` | 이름으로 내 영양제 찾기 (없으면 오류) |
| `registerUserProductSelf()` | 이름만으로 등록 (같은 이름이 있으면 오류) |

#### `back-test/product/service/UserProductIconTest.java` · 내 영양제 — 시험

아이콘 바꾸기. 본인 것만, 정해진 모양만 받는지 본다.

#### `front/app/my-supplements/page.tsx`

/my-supplements 화면. 등록한 영양제 목록, 상세 보기, 직접 등록, 삭제

- 연결: ScheduleContext(목록), my-supplements/api/supplementApi(삭제), SupplementList, SupplementDetailModal, ManualRegistrationForm

| 이름 | 하는 일 |
|---|---|
| `MySupplementsPage` | 내 영양제 화면 |
| `openRegisterModal` | 직접 등록 창을 연다 (고친다면 기존 값을 채워서) |

#### `front/features/my-supplements/api/mockData.ts` · 내 영양제 (예전)

검색 흉내용 가짜 영양제 목록

- 주의: 아무도 쓰지 않는 searchApi에서만 쓴다

#### `front/features/my-supplements/api/searchApi.ts` · 내 영양제 (예전)

가짜 목록에서 찾는 검색 흉내

- 주의: 어디서도 쓰지 않는다

| 이름 | 하는 일 |
|---|---|
| `searchSupplements` | 가짜 목록에서 이름으로 찾는다 |

#### `front/features/my-supplements/api/supplementApi.ts`

내 영양제 목록·등록·삭제, 오늘 복용 API

- 연결: /api/v1/products/user/*, /api/v1/intakes/*
- 주의: 이 중 쓰는 곳이 있는 것은 등록(self)과 삭제뿐이다

| 이름 | 하는 일 |
|---|---|
| `changeSupplementIcon` | 내 영양제 아이콘 모양 바꾸기 (PATCH /api/v1/products/user/{id}/icon) |

#### `front/features/my-supplements/components/ManualRegistrationForm.tsx`

이름과 알림 시간으로 영양제를 직접 등록하거나 고친다

- 연결: supplementApi.createUserProduct, notificationApi, ScheduleContext

| 이름 | 하는 일 |
|---|---|
| `ManualRegistrationForm` | 직접 등록 폼 |
| `handleSubmit` | 영양제를 만들고 알림을 맞춘다 |

#### `front/features/my-supplements/components/SupplementDetailModal.tsx`

영양제 하나의 복용 시간, 복용 상태, 아이콘 모양을 보고 고친다

- 연결: ScheduleContext, supplementApi.changeSupplementIcon, icons.tsx

| 이름 | 하는 일 |
|---|---|
| `handleSave` | 고른 요일을 주기로 저장한다 |
| `pickIcon` | 아이콘 모양을 바로 서버에 저장한다 (수정하기를 누르지 않아도 된다) |

#### `front/features/my-supplements/components/SupplementList.tsx`

복용 중·중단 탭과 영양제 목록 (더 보기)

| 이름 | 하는 일 |
|---|---|
| `slot` | 시각으로 아침·점심·저녁 아이콘 |
| `SupplementList` | 영양제 목록 |
| `filteredItems` | 고른 탭의 영양제만 |
| `displayedItems` | 보여 줄 만큼만 자른다 |
| `changeTab` | 탭을 바꾸고 더 보기를 처음으로 |

#### `front/features/my-supplements/icons.tsx`

영양제 아이콘 모양 9가지와, 고르지 않았을 때 이름으로 모양을 짐작하는 규칙. 색은 하나로 둔다.

- 연결: 백엔드 SupplementIcon(이름을 맞춘다), SupplementList, SupplementDetailModal, NowCard, 리포트
- 주의: 모양을 더하면 백엔드 SupplementIcon에도 같은 이름을 더한다

| 이름 | 하는 일 |
|---|---|
| `guessIcon` | 이름으로 모양을 짐작한다. 맞는 말이 없으면 캡슐 |
| `iconKeyOf` | 고른 모양이 있으면 그것, 없으면 이름으로 짐작한 모양 |
| `SupplementIcon` | 영양제 아이콘 하나 (색은 부모가 정한다) |

#### `front/features/notification/contexts/ScheduleContext.tsx` · 내 영양제·홈

오늘 먹을 영양제를 시간대별 일정으로 묶어 화면끼리 나눠 준다

- 연결: intakeApi(/api/v1/intakes/today, check), 홈, 내 영양제, 리포트
- 주의: 먹음 표시는 서버에서 user_product.active를 바꾼다 (복용 중과 오늘 먹음이 한 칸)

| 이름 | 하는 일 |
|---|---|
| `toggleScheduleActive` | 일정 하나를 켜고 끈다 (화면에서만) |
| `toggleMedicationStatus` | 영양제를 복용 중·중단으로 바꾼다 (화면에서만) |
| `useScheduleContext` | 일정 상태를 읽는 훅 |

### 홈 (4)

#### `front/app/page.tsx`

/ 화면. 인사, 지금 먹을 영양제, 오늘 일정을 보여 주고 먹음 표시를 한다

- 연결: ScheduleContext, features/home/components/*, services/useUserInfo

| 이름 | 하는 일 |
|---|---|
| `Home` | 홈 화면 |
| `loadData` | 사용자 이름과 오늘 일정을 다시 읽는다 |

#### `front/features/home/components/HomeHeader.tsx`

인사와 오늘 날짜

| 이름 | 하는 일 |
|---|---|
| `HomeHeader` | 홈 머리 |

#### `front/features/home/components/NowCard.tsx`

지금 먹을 차례인 영양제와 오늘 먹은 개수

| 이름 | 하는 일 |
|---|---|
| `slotName` | 시각으로 아침·점심·저녁 |
| `minutes` | "09:30"을 하루 몇 분째인지로 |
| `relative` | 지금 몇 분 지났는지, 몇 분 남았는지를 사람 말로 |

#### `front/features/home/components/TimelineSection.tsx`

오늘 일정을 시간 순으로 보여 주고 먹음 표시를 받는다

- 연결: ScheduleContext

### 복용 알림 (58)

#### `back/global/config/ShedLockConfig.java`

서버가 여러 대여도 알림 스케줄러가 한 곳에서만 돌게 DB 잠금(shedlock 표)을 쓴다.

| 이름 | 하는 일 |
|---|---|
| `lockProvider()` | DB 시각 기준 잠금 제공자 |

#### `back/notification/config/AsyncExecutorConfig.java`

알림용 비동기 스레드 풀.

- 주의: 이 풀(notificationExecutor)을 쓰는 곳이 없다 (FEATURES.md 문제 목록)

| 이름 | 하는 일 |
|---|---|
| `notificationExecutor()` | 알림용 스레드 풀 (쓰는 곳 없음) |

#### `back/notification/config/SchedulerThreadPoolConfig.java`

@Scheduled 작업(알림 스케줄러, SSE 하트비트, 요청 제한 정리)을 스레드 2개로 돌린다.

| 이름 | 하는 일 |
|---|---|
| `configureTasks()` | 스케줄러 스레드 풀(2개)을 정한다 |

#### `back/notification/controller/NotificationController.java`

알림 API. 실시간 연결(SSE), 알림 만들기·고치기·지우기, 먹음·미루기, 방해금지 시간, 푸시 토큰.

- 연결: NotificationService, SseService, FcmTokenService. 화면 features/alarms, home, notification
- 주의: GET /test는 시험 알림을 보내는 주소다. 푸시 토큰 API는 운영에서 꺼 둔 FCM용이다

| 이름 | 하는 일 |
|---|---|
| `subscribe()` | 앱을 연 동안 알림을 받을 실시간 연결(SSE)을 연다 (`GET /api/v1/notification/subscribe`) |
| `getSseStatus()` | 지금 실시간 연결이 있는지 (`GET /api/v1/notification/sse-status`) |
| `createNotification()` | 알림을 만든다 (`POST /api/v1/notification/`) |
| `enableToggleNotification()` | 알림 켜기·끄기 (`PUT /api/v1/notification/enable/toggle`) |
| `takenToggleNotification()` | 먹음 표시를 켜고 끈다 (`PUT /api/v1/notification/taken/toggle`) |
| `takenNotification()` | 먹음으로 표시하고 미루기를 지운다 (`PUT /api/v1/notification/taken`) |
| `getUsersNotification()` | 내 알림 전체 (`GET /api/v1/notification/info`) |
| `getUserProductNotification()` | 영양제 하나의 알림 (`GET /api/v1/notification/info/{userProductId}`) |
| `editNotification()` | 알림 시각·식전후·요일을 고친다 (`PUT /api/v1/notification/edit`) |
| `snoozeNotification()` | 10분 뒤 다시 알리게 미룬다 (`PUT /api/v1/notification/snooze`) |
| `getNotificationSetting()` | 방해금지 시간 조회 (`GET /api/v1/notification/setting`) |
| `createNotificationSetting()` | 방해금지 시간 저장 (없으면 만들고 있으면 고침) (`POST /api/v1/notification/setting`) |
| `editNotificationSetting()` | 방해금지 시간 고치기 (`PUT /api/v1/notification/setting`) |
| `deleteNotification()` | 알림을 지운다 (`DELETE /api/v1/notification/delete`) |
| `createToken()` | 푸시 토큰 저장 (FCM, 운영에서 꺼 둠) (`POST /api/v1/notification/token`) |
| `checkToken()` | 푸시 토큰이 있는지 확인 (FCM, 운영에서 꺼 둠) (`GET /api/v1/notification/verify`) |
| `testNotification()` | 실시간 연결로 시험 알림을 하나 보낸다 (`GET /api/v1/notification/test`) |

#### `back/notification/converter/NotificationConverter.java`

알림 엔티티를 응답 그릇으로 바꾼다.

| 이름 | 하는 일 |
|---|---|
| `from()` | 알림 하나를 응답으로 |

#### `back/notification/dto/NotificationEditRequest.java`

알림 고치기 요청 (시각, 식전후, 요일 1~7).

#### `back/notification/dto/NotificationEnableToggleResponse.java`

켜기·끄기 결과.

#### `back/notification/dto/NotificationIdRequest.java`

알림 번호만 담은 요청.

#### `back/notification/dto/NotificationListResponse.java`

내 알림 목록 응답.

#### `back/notification/dto/NotificationProductResponse.java`

영양제 하나의 알림 정보 (요일 포함).

#### `back/notification/dto/NotificationRequest.java`

알림 만들기 요청.

#### `back/notification/dto/NotificationResponse.java`

알림 하나 응답.

#### `back/notification/dto/NotificationSettingEditRequest.java`

방해금지 시간 고치기 요청.

#### `back/notification/dto/NotificationSettingRequest.java`

방해금지 시간 저장 요청.

#### `back/notification/dto/NotificationSettingResponse.java`

방해금지 시간 응답. 설정이 없으면 '꺼짐, 22:00~07:00'.

| 이름 | 하는 일 |
|---|---|
| `from()` | 저장된 설정을 응답으로 |
| `off()` | 설정이 없을 때의 기본값 (꺼짐, 22:00~07:00) |

#### `back/notification/dto/NotificationSnoozeRequest.java`

미루기 요청.

#### `back/notification/dto/NotificationTakenToggleResponse.java`

먹음 표시 결과.

#### `back/notification/dto/SseNotificationResponse.java`

실시간 연결로 보내는 알림 내용 (알림 번호들, 영양제 번호들, 문구, 종류).

#### `back/notification/entity/Notification.java`

알림 표(notification). 시각, 요일, 오늘 먹었는지, 미룬 시각, 오늘 울린 횟수, 그 상태의 날짜.

- 연결: NotificationService, NotificationRepository
- 주의: 옛 칸 isTaken, next_notify는 DB에 남아 있지만 코드가 읽지 않는다

| 이름 | 하는 일 |
|---|---|
| `create()` | 새 알림을 만든다 (오늘 날짜 상태로) |
| `onCreate()` | 저장할 때 만든 시각을 적는다 |
| `enable()` | 알림 켜기 |
| `disable()` | 알림 끄기 |
| `taken()` | 오늘 먹음으로 표시하고 미루기를 지운다 |
| `setTime()` | 시간을 바꾸면 이전 시간 기준의 미루기와 횟수는 버린다 |
| `snooze()` | 10분 뒤로 미루고 횟수를 처음부터 센다 |
| `markSent()` | 보낸 것으로 기록하고 10분 뒤 다시 보낼 시각을 정한다 |
| `isDue()` | 지금 보낼 차례인지 (켜짐, 안 먹음, 요일, 시각, 미룬 시각, 최대 3회) |
| `runsOn()` | 그 요일에 울리는지 (비어 있으면 매일) |
| `days()` | 저장된 요일 문자열을 요일 집합으로 |
| `changeDays()` | 요일을 바꾼다 (전부 고르면 비워서 매일) |
| `changeIntakeTime()` | 복용 시각을 바꾼다 |

#### `back/notification/entity/NotificationLog.java`

알림을 보낸 기록(notification_log).

- 주의: 기록을 남기는 코드가 지금은 없다. 영양제를 지울 때만 함께 지운다

#### `back/notification/entity/NotificationSetting.java`

방해금지 시간(notification_setting). 사용자마다 하나.

- 주의: user_id에 고유 조건이 없어 DB로는 둘 이상 생길 수 있다 (코드는 하나만 만든다)

| 이름 | 하는 일 |
|---|---|
| `disable()` | 끄기 |
| `changeQuietTime()` | 시작·끝 시각을 바꾼다 |

#### `back/notification/enums/NotificationEnums.java`

식전·식후·자기 전, 푸시 플랫폼(웹·안드로이드·iOS) 값 목록.

#### `back/notification/infrastructure/fcm/config/FirebaseConfig.java` · 복용 알림(푸시, 운영에서 꺼 둠)

Firebase 서비스 계정 키가 있으면 푸시를 켠다. 비어 있거나 파일이 없으면 경고만 남긴다.

| 이름 | 하는 일 |
|---|---|
| `initialize()` | 서버가 뜰 때 Firebase를 준비한다 (키가 없으면 건너뜀) |

#### `back/notification/infrastructure/fcm/sender/FcmSender.java` · 복용 알림(푸시, 운영에서 꺼 둠)

FCM으로 웹 푸시를 보낸다. 실패한 토큰은 끈다.

- 연결: NotificationService.deliver
- 주의: 안드로이드 발송(sendAndroid)은 쓰는 곳이 없다

| 이름 | 하는 일 |
|---|---|
| `sendAndroid()` | 안드로이드 푸시 (쓰는 곳 없음) |
| `addCallback()` | 발송 결과를 기다려 실패한 토큰을 끈다 |

#### `back/notification/infrastructure/fcm/token/FcmTokenRepository.java` · 복용 알림(푸시, 운영에서 꺼 둠)

푸시 토큰 조회.

#### `back/notification/infrastructure/fcm/token/FcmTokenRequest.java` · 복용 알림(푸시, 운영에서 꺼 둠)

푸시 토큰 저장 요청 (토큰, 기기 종류).

#### `back/notification/infrastructure/fcm/token/FcmTokenService.java` · 복용 알림(푸시, 운영에서 꺼 둠)

푸시 토큰을 저장·확인·끄기.

- 주의: updateTokenActive, existedByUserId는 쓰는 곳이 없다

| 이름 | 하는 일 |
|---|---|
| `verifyFcmToken()` | 켜진 토큰이 없으면 오류 |
| `findByUserIdAndPlatform()` | 사용자·기기 종류로 토큰 찾기 |
| `findAllByUserIdAndActiveTrue()` | 사용자의 켜진 토큰 전부 |
| `findByUserId()` | 사용자 토큰 하나 (없으면 오류) |
| `updateToken()` | 토큰 값을 바꾼다 |
| `updateTokenActive()` | 토큰 켜기·끄기 (쓰는 곳 없음) |
| `deactivateToken()` | 발송에 실패한 토큰을 끈다 |
| `existedByUserId()` | 토큰이 있는지 (쓰는 곳 없음) |

#### `back/notification/infrastructure/fcm/token/UserFcmToken.java` · 복용 알림(푸시, 운영에서 꺼 둠)

푸시 토큰 표(user_fcm_token). 사용자·기기 종류마다 하나.

| 이름 | 하는 일 |
|---|---|
| `UserFcmToken()` | 토큰 한 줄을 만든다 (내부용) |
| `createToken()` | 새 토큰 |
| `updateToken()` | 새 토큰을 받았으면 이전 실패로 꺼졌던 것도 다시 켠다 |

#### `back/notification/repository/NotificationLogRepository.java`

알림 기록 조회와 지우기.

#### `back/notification/repository/NotificationRepository.java`

알림 조회. 날짜가 바뀐 알림을 새 하루로 돌리는 쿼리가 있다.

| 이름 | 하는 일 |
|---|---|
| `fillMissingStateDate()` | 이 칸이 생기기 전에 만든 알림: 오늘 복용 상태는 그대로 두고 날짜만 채운다 |

#### `back/notification/repository/NotificationSettingRepository.java`

방해금지 설정 조회.

#### `back/notification/service/NotificationScheduler.java`

매분 알림 처리를 부른다. ShedLock으로 한 곳에서만 돈다.

- 연결: NotificationService.processNotifications

| 이름 | 하는 일 |
|---|---|
| `sendNotifications()` | 매분 0초에 보낼 알림을 처리한다 (스케줄러) |

#### `back/notification/service/NotificationService.java`

알림의 중심. 매분 보낼 알림을 골라 사용자별로 묶고, 방해금지를 지키고, 실시간 연결이 있으면 SSE·없으면 푸시로 보낸다. 실제로 보냈을 때만 기록한다.

- 연결: NotificationController, NotificationScheduler, SseService, FcmSender, IntakeService
- 주의: sendTestNotification, verifyNotificationLog는 쓰는 곳이 없다

| 이름 | 하는 일 |
|---|---|
| `enableToggleNotification()` | 켜기·끄기를 뒤집는다 |
| `takenToggleNotification()` | 먹음 표시를 뒤집는다 |
| `snoozeNotification()` | 10분 뒤로 미룬다 |
| `clearSnooze()` | 미루기를 지운다 |
| `intake()` | 먹음으로 표시한다 |
| `getUserNotification()` | 내 알림 전체 |
| `getUserProductNotification()` | 영양제 하나의 알림 (없으면 오류) |
| `editNotification()` | 식전후·시각·요일을 고친다 |
| `getNotificationSetting()` | 방해금지 설정 (없으면 기본값) |
| `saveNotificationSetting()` | 방해금지 시간은 사용자마다 하나. 없으면 만들고 있으면 고친다. |
| `toDays()` | 요일 숫자(1~7)를 요일 집합으로 |
| `verifyNotification()` | 내 알림인지 확인하고 돌려준다 (남의 것이면 없는 것으로) |
| `verifyNotificationLog()` | 내 알림 기록인지 확인 (쓰는 곳 없음) |
| `sendTestNotification()` | 시험 알림 (쓰는 곳 없음) |
| `deliver()` | 앱이 열려 있으면 SSE, 아니면 푸시. 하나라도 실제로 나갔을 때만 true |
| `isQuietTime()` | 지금 방해금지 시간인지 |
| `isBetween()` | 시각이 범위 안인지 (자정을 넘는 범위 포함) |
| `findByUserIdAndPlatform()` | 푸시 토큰 찾기 |
| `createNotification()` | 영양제 등록 때 알림을 만든다 |
| `findAllByUserId()` | 사용자의 알림 전부 |
| `findByUserIdAndUserProductId()` | 영양제 하나의 알림 |
| `deleteNotification()` | 내 알림을 지운다 |

#### `back/notification/service/SseService.java`

앱을 연 사용자와의 실시간 연결(SSE)을 들고, 알림과 15초마다 하트비트를 보낸다.

- 연결: NotificationController.subscribe, NotificationService.deliver
- 주의: 연결은 서버 메모리에 있다. 서버를 여러 대로 늘리면 옮겨야 한다

| 이름 | 하는 일 |
|---|---|
| `subscribe()` | 사용자의 새 연결을 연다 (이전 연결은 닫는다) |
| `sendNotification()` | @return 실제로 전송했으면 true |
| `isUserConnected()` | 지금 연결이 있는지 |

#### `back-test/FcmNotificationTest.java` · 복용 알림(푸시, 운영에서 꺼 둠) — 시험

FCM 토큰 저장과 푸시 발송 통합 시험.

- 주의: 지금 실패한다 (시험용 스프링 환경이 뜨지 않음)

#### `back-test/notification/NotificationDueTest.java` · 복용 알림 — 시험

알림이 울릴 때를 고른다 (밤에 만든 아침 알림, 자정 미루기, 최대 3회, 요일).

#### `front/app/reminders/page.tsx`

/reminders 화면

- 연결: features/alarms/AlarmsScreen

| 이름 | 하는 일 |
|---|---|
| `RemindersPage` | 알림 화면 |

#### `front/app/settings/notification/page.tsx`

/settings/notification 화면. 알림 화면과 같은 것을 보여 준다

- 연결: features/alarms/AlarmsScreen

#### `front/components/NotificationModal/index.tsx`

알림 일정 하나를 보여 주고 먹음·나중에를 고르는 창

- 주의: 어느 화면도 쓰지 않는다 (지금은 NotificationToast가 이 일을 한다)

| 이름 | 하는 일 |
|---|---|
| `handleConfirmClick` | 먹음을 눌렀을 때 |
| `handleSnoozeClick` | 나중에를 눌렀을 때 |

#### `front/features/alarms/AlarmsScreen.tsx`

알림 목록, 켜고 끄기, 시간·요일 고치기, 삭제, 방해금지 시간을 한 화면에서 한다

- 연결: features/alarms/api, PushStatus, 백엔드 NotificationController
- 주의: 이 기능의 대표 화면. 알림을 실제로 보내는 일은 백엔드 스케줄러가 한다 (SSE 우선, 없으면 FCM)

| 이름 | 하는 일 |
|---|---|
| `until` | 다음 알림까지 남은 시간을 사람 말로 |
| `SLOT` | 알림 시간으로 아침·점심·저녁을 고른다 |
| `AlarmsScreen` | 알림 화면 |
| `load` | 알림 목록과 방해금지 시간을 읽는다 |
| `EditSheet` | 알림 하나를 고치는 아래 창 |

#### `front/features/alarms/api.ts`

알림 화면이 부르는 API와 요일·시간 글자 다루기

- 연결: /api/v1/notification/*

| 이름 | 하는 일 |
|---|---|
| `parseDays` | "1,3,5"를 요일 숫자 배열로 (없으면 매일) |
| `describeDays` | 요일 배열을 "매일", "평일" 같은 말로 |
| `runsToday` | 오늘 울리는 알림인지 |
| `formatTime` | "09:00"을 "오전 9:00"으로 |
| `fetchAlarms` | 내 알림 목록 |
| `toggleAlarm` | 알림 켜고 끄기 |
| `saveAlarm` | 알림 시간·끼니·요일 저장 |
| `deleteAlarm` | 알림 삭제 |
| `fetchQuietHours` | 방해금지 시간 읽기 |
| `saveQuietHours` | 방해금지 시간 저장 |

#### `front/features/alarms/PushStatus.tsx`

이 기기에서 푸시를 받을 수 있는지 보여 주고 권한을 요청한다

- 연결: notification/hooks/useFCM
- 주의: 운영에서는 Firebase 값을 넣지 않아 꺼 둔 상태로 보인다

| 이름 | 하는 일 |
|---|---|
| `noSubscribe` | 바뀔 일이 없는 값을 읽을 때 쓰는 빈 구독 |
| `PushStatus` | 푸시가 왜 안 오는지 알 수 있게, 실제 상태를 그대로 보여 준다 |

#### `front/features/notification/api/fcmApi.ts` · 복용 알림 (푸시)

FCM 토큰 저장·삭제·확인, 시험 알림

- 연결: /api/v1/notification/token, verify, test, notification/hooks/useFCM

#### `front/features/notification/api/index.ts` · 복용 알림 (예전)

알림 설정을 브라우저에 저장하고 방해금지만 서버에 보낸다

- 주의: 쓰는 곳은 useNotificationSettings뿐인데 그 훅도 아무도 쓰지 않는다

#### `front/features/notification/api/notificationApi.ts`

알림 API 모음 (만들기, 켜고 끄기, 먹음, 나중에, 방해금지, 토큰)

- 연결: /api/v1/notification/*
- 주의: alarms/api.ts와 겹친다. 쓰는 곳은 직접 등록 폼과 알림 토스트뿐이다

#### `front/features/notification/components/FCMPermissionBanner.tsx` · 복용 알림 (푸시)

푸시 권한을 묻는 띠

- 주의: 어디서도 쓰지 않는다 (지금은 alarms/PushStatus)

| 이름 | 하는 일 |
|---|---|
| `handleRequestPermission` | 권한을 요청한다 |
| `handleDismiss` | 띠를 닫는다 |

#### `front/features/notification/components/FCMPermissionRequest.tsx` · 복용 알림 (푸시)

푸시 권한을 묻는 창

- 주의: 어디서도 쓰지 않는다

| 이름 | 하는 일 |
|---|---|
| `handleAllow` | 권한을 요청한다 |
| `handleDismiss` | 다시 묻지 않게 기억한다 |
| `handleReconsider` | 거절 안내를 닫는다 |

#### `front/features/notification/components/NotificationManagerEnhanced.tsx`

SSE로 받은 알림을 토스트로 띄우고 먹음·나중에를 서버에 보낸다

- 연결: hooks/useSSE, NotificationToast, notificationApi(taken, snooze), app/layout.tsx
- 주의: 화면이 열려 있을 때만 받는다. 닫혀 있으면 백엔드가 FCM으로 보낸다

| 이름 | 하는 일 |
|---|---|
| `NotificationManagerEnhanced` | 알림 토스트 관리 |
| `onToastConfirm` | 먹음을 서버에 보내고 일정을 새로 읽는다 |
| `onToastSnooze` | 나중에 알림을 서버에 보낸다 |

#### `front/features/notification/components/NotificationToast.tsx`

화면 위에 뜨는 알림 (먹음, 나중에, 닫기)

| 이름 | 하는 일 |
|---|---|
| `NotificationToast` | 알림 토스트 |

#### `front/features/notification/hooks/useFCM.ts` · 복용 알림 (푸시)

푸시 권한을 묻고 FCM 토큰을 받아 서버에 저장한다

- 연결: lib/firebase, api/fcmApi
- 주의: Firebase 값이 없으면 지원 안 함으로 끝난다 (운영에서 꺼 둠)

| 이름 | 하는 일 |
|---|---|
| `fetchAndSaveToken` | 토큰을 받아 서버에 저장한다 |
| `requestPermission` | 브라우저 알림 권한을 묻는다 |
| `clearToken` | 토큰을 지운다 |

#### `front/features/notification/hooks/useNotification.ts` · 복용 알림 (예전)

브라우저 알림을 직접 띄우던 훅

- 주의: 어디서도 쓰지 않는다

| 이름 | 하는 일 |
|---|---|
| `useNotification` | 브라우저 알림 훅 |

#### `front/features/notification/hooks/useNotificationHandlers.ts`

먹음·나중에 처리와 나중에 띠 상태

- 연결: NotificationManagerEnhanced, intakeApi, notificationApi

| 이름 | 하는 일 |
|---|---|
| `useNotificationHandlers` | 알림 버튼 처리 훅 |
| `dismissSnoozeBanner` | 나중에 띠를 닫는다 |

#### `front/features/notification/hooks/useNotificationSettings.ts` · 복용 알림 (예전)

브라우저에 저장하던 알림 설정 훅

- 주의: 쓰는 곳은 아무도 쓰지 않는 파일(FCMPermissionRequest, useNotification)뿐이다

| 이름 | 하는 일 |
|---|---|
| `useNotificationSettings` | 알림 설정 훅 |
| `toggleMissed` | 놓친 알림 켜고 끄기 |
| `updateDndTime` | 방해금지 시각 바꾸기 |
| `addSchedule` | 복용 시간 하나 더하기 |
| `removeSchedule` | 복용 시간 하나 빼기 |

#### `front/features/notification/hooks/useSSE.tsx`

서버와 SSE로 이어 두고 알림이 오면 넘긴다

- 연결: GET /api/v1/notification/subscribe, 백엔드 SseService
- 주의: 로그인 화면에서는 잇지 않는다

| 이름 | 하는 일 |
|---|---|
| `processNotification` | 받은 알림을 넘긴다 |

#### `front/features/notification/types/index.ts`

알림 설정 모양과 기본값

#### `front/features/notification/utils/apiMapper.ts` · 복용 알림 (예전)

서버 응답을 화면 모양으로 바꾸던 함수

- 주의: 어디서도 쓰지 않는다

#### `front/features/notification/utils/validation.ts` · 복용 알림 (예전)

시간·주기 입력 확인

- 주의: 어디서도 쓰지 않는다

#### `front/lib/firebase.ts` · 복용 알림 (푸시)

Firebase 앱과 메시징을 필요할 때 만든다

- 주의: NEXT_PUBLIC_FIREBASE_* 값이 없으면 null을 돌려준다 (운영에서 꺼 둠)

| 이름 | 하는 일 |
|---|---|
| `pushConfigured` | 토큰을 받으려면 VAPID 공개 키가 꼭 필요하다. 빌드할 때 NEXT_PUBLIC_FIREBASE_VAPID_KEY로 넣는다. |
| `firebaseApp` | Firebase 앱을 한 번만 만든다 |

### 복용 기록 (5)

#### `back/intake/controller/IntakeController.java`

오늘 먹을 영양제 목록과 먹음 표시 API.

- 연결: IntakeService
- 주의: 먹음 표시가 user_product.active(복용 중 여부)를 바꾼다. 날짜별 복용 기록(intake_record)과 이어져 있지 않다 (FEATURES.md 문제 목록)

#### `back/intake/dto/IntakeCheckRequest.java`

먹음 표시 요청 (내 영양제 번호).

#### `back/intake/dto/IntakeResponse.java`

오늘 먹을 영양제 한 줄.

#### `back/intake/service/IntakeService.java`

날짜별로 먹을 영양제를 고르고 먹음 표시를 한다.

- 연결: IntakeController, UserProductRepository, NotificationRepository

| 이름 | 하는 일 |
|---|---|
| `toIntakeResponse()` | 내 영양제를 화면용 한 줄로 바꾼다 |

#### `front/features/notification/api/intakeApi.ts`

먹음 표시와 오늘 먹을 목록 API

- 연결: /api/v1/intakes/check, /today, ScheduleContext

### 로그인·가입 (40)

#### `back/auth/client/KakaoOAuthClient.java` · 로그인(카카오, 운영에서 꺼 둠)

카카오 인가 코드로 토큰을 받고 사용자 정보를 가져온다.

- 연결: AuthController /oauth/login
- 주의: 카카오 주소가 코드에 박혀 있다. 운영 키는 비어 있다

| 이름 | 하는 일 |
|---|---|
| `KakaoOAuthClient()` | Spring Boot의 WebClient.Builder를 받아야 계측(메트릭, 트레이스)이 붙는다 |
| `getAccessToken()` | 카카오 인가 코드로 액세스 토큰을 받는다 |

#### `back/auth/controller/AuthController.java`

가입, 이메일 로그인, 카카오 로그인, 로그아웃 API. 토큰은 쿠키로 준다.

- 연결: AuthService, CookieUtil, KakaoOAuthClient, RateLimiter(로그인 시도 제한). 화면 features/login·signup

#### `back/auth/controller/TestLoginController.java` · 로그인(시험용)

비밀번호 없이 1번 계정으로 들어가는 시험용 주소. TEST_LOGIN_ENABLED=true일 때만 생긴다.

- 연결: AuthService.getTestUser

#### `back/auth/dto/KakaoRequest.java` · 로그인(카카오, 운영에서 꺼 둠)

카카오 인가 코드 요청 그릇.

#### `back/auth/dto/KakaoTokenResponse.java` · 로그인(카카오, 운영에서 꺼 둠)

카카오 토큰 응답 그릇.

#### `back/auth/dto/KakaoUserInfo.java` · 로그인(카카오, 운영에서 꺼 둠)

카카오 사용자 정보 중 쓰는 것만 (번호, 이메일, 이름).

#### `back/auth/dto/KakaoUserResponse.java` · 로그인(카카오, 운영에서 꺼 둠)

카카오 사용자 정보 응답 그릇.

#### `back/auth/dto/LoginRequest.java`

이메일 로그인 요청.

#### `back/auth/dto/LoginResponse.java`

로그인 응답. 화면에 쓸 이름만 준다 (토큰은 쿠키로).

#### `back/auth/dto/SignupRequest.java`

가입 요청과 입력 검사 규칙.

#### `back/auth/service/AuthService.java`

로그인·가입·카카오 로그인·로그아웃을 UserService에 넘긴다.

- 연결: AuthController, TestLoginController, UserService

| 이름 | 하는 일 |
|---|---|
| `KakaoLogin()` | 카카오 사용자가 있으면 그 계정으로, 없으면 새로 만든다 |
| `signUp()` | 가입 |
| `getTestUser()` | 시험용 1번 계정을 돌려준다 |

#### `back/global/util/CookieUtil.java` · 인증

토큰 쿠키를 만들고 지운다 (HttpOnly, SameSite=Lax, Secure는 설정).

- 주의: 리프레시 토큰 쿠키 메서드는 쓰는 곳이 없다

| 이름 | 하는 일 |
|---|---|
| `createAccessToken()` | 액세스 토큰 쿠키 |
| `createRefreshToken()` | 리프레시 토큰 쿠키 (쓰는 곳 없음) |
| `deleteAccessToken()` | 액세스 토큰 쿠키 지우기 |
| `deleteRefreshToken()` | 리프레시 토큰 쿠키 지우기 (쓰는 곳 없음) |

#### `back/global/util/OAuthResponseUtil.java` · 로그인(카카오, 운영에서 꺼 둠)

쿠키를 붙여 화면 주소로 돌려보내는 응답.

| 이름 | 하는 일 |
|---|---|
| `redirectWithCookies()` | 쿠키를 붙여 다른 주소로 보낸다 |

#### `back/security/config/PasswordEncoderConfig.java`

비밀번호를 BCrypt로 저장·비교한다.

| 이름 | 하는 일 |
|---|---|
| `passwordEncoder()` | BCrypt 비밀번호 인코더 |

#### `back/security/config/SecurityConfig.java` · 인증

어떤 주소를 로그인 없이 열지, CORS, JWT 필터 순서를 정한다.

- 연결: JwtAuthenticationFilter, SecurityUrls, 오류 처리기 두 개
- 주의: CORS 허용 주소(localhost:3000, 운영 주소)가 코드에 박혀 있다

| 이름 | 하는 일 |
|---|---|
| `filterChain()` | 보안 규칙: 공개 주소, 세션 없음, JWT 필터, 오류 처리기 |

#### `back/security/contants/SecurityUrls.java` · 인증

로그인 없이 여는 주소 목록.

- 연결: SecurityConfig
- 주의: 폴더 이름 오타 contants (constants)

#### `back/security/filter/JwtAuthenticationFilter.java` · 인증

요청마다 쿠키의 JWT를 확인해 로그인한 사용자를 정한다.

- 연결: JwtTokenResolver, JwtTokenProvider, SecurityConfig

| 이름 | 하는 일 |
|---|---|
| `doFilterInternal()` | 쿠키 토큰이 맞으면 로그인 상태로 둔다 |
| `shouldNotFilter()` | 로그인·가입 같은 공개 주소는 확인하지 않는다 |

#### `back/security/handler/AccessDeniedHandlerImpl.java` · 인증

권한이 없을 때 403을 JSON으로 돌려준다.

| 이름 | 하는 일 |
|---|---|
| `handle()` | 권한 없음 응답을 쓴다 |

#### `back/security/handler/AuthenticationEntryPointImpl.java` · 인증

로그인하지 않았을 때 401을 JSON으로 돌려준다.

| 이름 | 하는 일 |
|---|---|
| `commence()` | 로그인 필요 응답을 쓴다 |

#### `back/security/principal/UserPrincipal.java` · 인증

로그인한 사용자 정보(번호, 역할). 컨트롤러가 @AuthenticationPrincipal로 받는다.

| 이름 | 하는 일 |
|---|---|
| `getUserId()` | 사용자 번호 |
| `getAuthorities()` | 역할을 ROLE_ 권한으로 |

#### `back/security/service/CustomUserDetailsService.java` · 인증

토큰 속 사용자 번호로 사용자를 찾는다.

- 연결: JwtTokenProvider.getAuthentication

| 이름 | 하는 일 |
|---|---|
| `loadUserByUsername()` | 사용자 번호로 사용자를 찾아 로그인 정보로 바꾼다 |

#### `back/security/token/JwtTokenProvider.java` · 인증

JWT를 만들고 확인한다. 서명 키가 비었거나 예전 공개 기본값이면 서버가 뜨지 않는다.

- 연결: AuthController, JwtAuthenticationFilter
- 주의: 만료 시간(액세스 60분, 리프레시 24시간)이 코드에 박혀 있다. 리프레시 토큰은 만들기만 하고 쓰는 곳이 없다

| 이름 | 하는 일 |
|---|---|
| `JwtTokenProvider()` | 서명 키를 확인하고 준비한다 |
| `createAccessToken()` | 60분짜리 액세스 토큰 |
| `createRefreshToken()` | 24시간짜리 리프레시 토큰 (쓰는 곳 없음) |
| `validateToken()` | 토큰 서명·만료 확인 |
| `getAuthentication()` | 토큰으로 로그인 정보를 만든다 |
| `getUserId()` | 토큰에서 사용자 번호를 꺼낸다 |

#### `back/security/token/JwtTokenResolver.java` · 인증

요청 쿠키에서 액세스 토큰을 꺼낸다.

| 이름 | 하는 일 |
|---|---|
| `resolve()` | ACCESS_TOKEN 쿠키 값을 꺼낸다 |

#### `back-test/auth/controller/AuthControllerTest.java` · 로그인·가입 — 시험

가입·로그인 API를 스프링 없이(Standalone) 시험한다.

#### `back-test/auth/service/AuthServiceTest.java` · 로그인·가입 — 시험

AuthService 단위 시험 (로그인, 가입, 카카오).

#### `front/app/find-password/page.tsx` · 비밀번호 찾기

/find-password 화면. 이메일을 받으면 "보냈어요" 화면을 띄운다

- 연결: features/find-password/components/FindPasswordForm, EmailSentMessage
- 주의: 서버를 부르지 않는다. 1.5초 기다린 뒤 보낸 것처럼 보여 줄 뿐이다 (백엔드에 비밀번호 찾기 API가 없다)

| 이름 | 하는 일 |
|---|---|
| `FindPasswordPage` | 비밀번호 찾기 화면 |
| `handleFindPassword` | 이메일을 받아 보낸 것처럼 화면만 바꾼다 (서버 호출 없음) |

#### `front/app/login/page.tsx` · 로그인

/login 화면. 카카오 코드를 읽으려고 Suspense 안에 로그인 화면을 둔다

- 연결: features/login

| 이름 | 하는 일 |
|---|---|
| `LoginPage` | 로그인 화면 |

#### `front/app/signup/page.tsx` · 회원가입

/signup 화면. 입력을 받아 POST /api/v1/auth/signup 으로 가입시킨다

- 연결: features/signup/components/SignupForm, 백엔드 AuthController
- 주의: 나이대는 '60대+'까지만 바꾼다 (백엔드에는 70대 이상 값이 있다)

| 이름 | 하는 일 |
|---|---|
| `SignupPage` | 회원가입 화면 |
| `handleSignup` | 나이대를 서버 값으로 바꿔 가입을 요청한다 |

#### `front/features/find-password/components/AuthShell.tsx` · 비밀번호 찾기

로고·제목이 있는 인증 화면 틀

#### `front/features/find-password/components/EmailSentMessage.tsx` · 비밀번호 찾기

"메일을 보냈어요" 안내

- 주의: 실제로는 메일을 보내지 않는다

| 이름 | 하는 일 |
|---|---|
| `EmailSentMessage` | 메일 보냄 안내 |

#### `front/features/find-password/components/FindPasswordForm.tsx` · 비밀번호 찾기

이메일 입력 폼

| 이름 | 하는 일 |
|---|---|
| `FindPasswordForm` | 이메일 입력 폼 |

#### `front/features/find-password/components/ResetPasswordForm.tsx` · 비밀번호 찾기

새 비밀번호 입력 폼

- 주의: 아무도 쓰지 않는 find-password/index에서만 쓴다

| 이름 | 하는 일 |
|---|---|
| `ResetPasswordForm` | 새 비밀번호 폼 |
| `handleSubmit` | 두 비밀번호가 같은지 보고 넘긴다 |

#### `front/features/find-password/components/VerifyCodeForm.tsx` · 비밀번호 찾기

인증 번호 입력 폼

- 주의: 아무도 쓰지 않는 find-password/index에서만 쓴다

| 이름 | 하는 일 |
|---|---|
| `VerifyCodeForm` | 인증 번호 폼 |

#### `front/features/find-password/index.tsx` · 비밀번호 찾기

이메일, 인증 번호, 새 비밀번호 세 단계 흐름 (모두 흉내만 낸다)

- 주의: 어디서도 쓰지 않는다. 화면은 app/find-password/page가 맡는다

| 이름 | 하는 일 |
|---|---|
| `FindPasswordFeature` | 비밀번호 찾기 세 단계 |

#### `front/features/login/components/LoginForm.tsx` · 로그인

이메일·비밀번호 입력과 카카오 로그인 버튼 (카카오 값이 있을 때만)

| 이름 | 하는 일 |
|---|---|
| `LoginForm` | 로그인 폼 |
| `handleEmailChange` | 이메일을 받고 맞는지 본다 |
| `handlePasswordChange` | 비밀번호를 받고 맞는지 본다 |
| `handleSubmit` | 둘 다 맞으면 로그인을 요청한다 |

#### `front/features/login/index.tsx` · 로그인

이메일·카카오 로그인을 부르고 홈으로 보낸다

- 연결: /api/v1/auth/login, /api/v1/auth/oauth/login, 백엔드 AuthController
- 주의: 이 기능의 대표 파일. 로그인 쿠키는 서버가 심고 화면에는 이름만 남긴다. 카카오는 운영에서 꺼 둠

| 이름 | 하는 일 |
|---|---|
| `errorMessage` | 서버 오류 메시지를 사람 말로 |
| `LoginFeature` | 로그인 화면 |

#### `front/features/signup/components/SignupForm.tsx` · 회원가입

이름, 이메일, 비밀번호, 성별, 나이대 입력과 확인

| 이름 | 하는 일 |
|---|---|
| `SignupForm` | 가입 폼 |
| `validateEmail` | 이메일 모양인지 |
| `handleEmailChange` | 이메일을 받고 확인한다 |
| `validatePassword` | 8자 이상, 영문·숫자·특수문자 |
| `handlePasswordChange` | 비밀번호를 받고 확인한다 |
| `handleConfirmPasswordChange` | 확인 칸이 같은지 본다 |
| `handleSubmit` | 모두 맞으면 가입을 요청한다 |
| `err` | 오류 글을 입력칸 표시로 |

#### `front/features/signup/index.tsx` · 회원가입

예전 가입 흐름

- 주의: 어디서도 쓰지 않는다. 화면은 app/signup/page가 맡는다

| 이름 | 하는 일 |
|---|---|
| `SignupFeature` | 예전 가입 흐름 |
| `handleSignup` | 가입을 요청한다 |

#### `front/proxy.ts` · 로그인

로그인 쿠키가 없으면 보호된 화면에서 /login으로 보낸다 (Next 16 proxy)

- 주의: 쿠키가 있는지만 본다. 토큰이 맞는지는 백엔드가 본다

| 이름 | 하는 일 |
|---|---|
| `proxy` | 요청마다 로그인 쿠키를 보고 보낼 곳을 정한다 |

#### `front/services/authService.ts` · 로그인

이메일 로그인 API

- 연결: POST /api/v1/auth/login

| 이름 | 하는 일 |
|---|---|
| `login` | 이메일·비밀번호로 로그인한다 |

### 내 정보 (21)

#### `back/user/controller/UserController.java` · 계정

내 이름, 내 정보(질환 포함), 정보 수정 API.

- 연결: UserService. 화면 mypage, settings

#### `back/user/dto/UpdateUserRequest.java` · 계정

정보 수정 요청 (이름, 나이대, 성별, 질환 번호).

#### `back/user/dto/UserDataResponse.java` · 계정

내 기본 정보 (이메일, 이름, 나이대, 성별).

#### `back/user/dto/UserInfoResponse.java` · 계정

내 정보 화면 응답. 기본 정보, 내 질환, 고를 수 있는 질환 전체.

#### `back/user/dto/UsernameResponse.java` · 계정

이름만 담은 응답 (홈 인사말용).

#### `back/user/entity/User.java` · 계정

사용자 표(user). 이메일·카카오 가입, 나이대·성별, 상태.

- 연결: UserProduct, Notification, UserDisease 등이 가리킨다

| 이름 | 하는 일 |
|---|---|
| `User()` | 모든 칸을 받는 내부 생성자 |
| `createLocalUser()` | 이메일 가입 사용자를 만든다 |
| `createKakaoUser()` | 카카오 가입 사용자를 만든다 |

#### `back/user/enums/UserEnums.java` · 계정

역할, 상태, 로그인 방식, 나이대(10대~90대), 성별 값 목록.

#### `back/user/repository/UserRepository.java` · 계정

사용자 조회 (이메일, 카카오 번호).

#### `back/user/service/UserService.java` · 계정, 로그인·가입

로그인 확인, 가입, 내 정보 조회·수정(질환 포함).

- 연결: AuthService, UserController, UserProductService, UserDiseaseRepository
- 주의: 시험용 계정은 1번으로 박혀 있다. deleteUser·findByUserEmail은 쓰는 곳이 없다

#### `back-test/user/controller/UserControllerIntegrationTest.java` · 계정 — 시험

내 정보 API가 DB 값을 그대로 돌려주는지.

- 주의: 지금 실패한다 (시험용 스프링 환경이 뜨지 않음)

#### `back-test/user/controller/UserControllerTest.java` · 계정 — 시험

내 이름·정보·수정 API.

- 주의: 지금 실패한다 (시험용 스프링 환경이 뜨지 않음)

#### `back-test/user/service/UserServiceTest.java` · 계정 — 시험

UserService 단위 시험 (로그인 확인, 가입, 정보 수정, 질환).

#### `front/app/mypage/edit/page.tsx`

/mypage/edit 화면. 이름·성별·나이대를 고친다

- 연결: services/useUserInfo, services/userService.updateUserInfo, PUT /api/v1/user/edit

| 이름 | 하는 일 |
|---|---|
| `EditProfilePage` | 내 정보 고치기 화면 (정보를 읽은 뒤 폼을 띄운다) |
| `EditProfileForm` | 내 정보 입력 폼 |
| `handleSubmit` | 고친 정보를 서버에 저장한다 |

#### `front/app/mypage/page.tsx`

/mypage 화면

- 연결: features/mypage/MyPageScreen

| 이름 | 하는 일 |
|---|---|
| `Page` | 마이페이지 화면 |

#### `front/app/mypage/security/page.tsx`

/mypage/security 화면 (비밀번호 변경, 탈퇴)

- 연결: features/mypage/SecuritySettings

| 이름 | 하는 일 |
|---|---|
| `SecurityPage` | 보안 설정 화면 |

#### `front/app/settings/page.tsx`

/settings 화면 (마이페이지와 같다)

- 연결: features/mypage/MyPageScreen

| 이름 | 하는 일 |
|---|---|
| `Page` | 설정 화면 |

#### `front/features/mypage/MyPageScreen.tsx`

마이페이지. 내 정보, 화면 모드, 알림, 보안, 로그아웃으로 가는 메뉴

- 연결: services/useUserInfo, services/userService.logout, contexts/ThemeContext
- 주의: 이 기능의 대표 화면

#### `front/features/mypage/SecuritySettings.tsx`

비밀번호 변경과 회원 탈퇴

- 연결: services/userService.changePassword, WithdrawalModal
- 주의: 비밀번호 변경 API(PUT /api/v1/user/password)가 백엔드에 없어 늘 실패한다

| 이름 | 하는 일 |
|---|---|
| `SecuritySettings` | 보안 설정 화면 |
| `validatePassword` | 8자 이상, 영문·숫자·특수문자 |
| `handlePasswordChange` | 비밀번호 변경을 요청한다 |
| `handleWithdrawalClick` | 탈퇴 확인 창을 연다 |

#### `front/features/mypage/WithdrawalModal.tsx`

회원 탈퇴 확인 창

- 연결: services/userService.withdrawUser
- 주의: 탈퇴 API(DELETE /api/v1/user/me)가 백엔드에 없어 늘 실패한다. 입력한 비밀번호도 서버에 보내지 않는다

| 이름 | 하는 일 |
|---|---|
| `WithdrawalModal` | 탈퇴 확인 창 |
| `handleWithdraw` | 동의하면 탈퇴를 요청한다 |

#### `front/services/userService.ts`

내 이름·정보 읽기, 고치기, 비밀번호 변경, 탈퇴, 로그아웃 API

- 연결: /api/v1/user/*, /api/v1/auth/logout
- 주의: changePassword(PUT /user/password)와 withdrawUser(DELETE /user/me)는 백엔드에 없는 주소를 부른다

| 이름 | 하는 일 |
|---|---|
| `fetchUserName` | 내 이름 |
| `fetchUserInfo` | 내 정보 |
| `updateUserInfo` | 내 정보 고치기 |
| `changePassword` | 비밀번호 변경 (백엔드에 없는 API) |
| `withdrawUser` | 탈퇴 (백엔드에 없는 API) |
| `logout` | 로그아웃 |

#### `front/services/useUserInfo.ts`

사용자 정보를 한 번 읽어 화면끼리 나눠 쓴다

- 연결: services/userService.fetchUserInfo

| 이름 | 하는 일 |
|---|---|
| `emit` | 기다리는 화면들에 새 상태를 알린다 |
| `loadUserInfo` | 같은 시각에 여러 화면이 불러도 요청은 한 번만 보낸다. |
| `prefetchUserInfo` | 탭을 누르는 순간 미리 받아 둔다. 이미 있으면 아무것도 하지 않는다. |
| `clearUserInfo` | 로그인·로그아웃·탈퇴·정보 수정 뒤에 부른다. 다른 사람 정보가 남지 않게 한다. |
| `useUserInfo` | 사용자 정보를 읽는 훅 |

### 질환 (8)

#### `back/disease/controller/DiseaseController.java`

질환 목록 API (내 정보에서 고르는 55개).

- 연결: DiseaseService. 화면 mypage/edit

| 이름 | 하는 일 |
|---|---|
| `getDisease()` | 질환 전체 목록 (`GET /api/v1/diseases`) |

#### `back/disease/entity/Disease.java`

질환 표(disease). 이름은 겹치지 않는다.

- 연결: UserDisease

#### `back/disease/entity/UserDisease.java`

사용자와 질환을 잇는 표(user_disease).

- 연결: User, Disease

#### `back/disease/repository/DiseaseRepository.java`

질환 표 조회.

#### `back/disease/repository/UserDiseaseRepository.java`

내 질환 조회와 지우기.

- 연결: UserService(정보 수정), UserDiseaseService

#### `back/disease/service/DiseaseService.java`

질환 목록을 돌려준다.

| 이름 | 하는 일 |
|---|---|
| `findAllDisease()` | 질환 전체 목록 |

#### `back/disease/service/UserDiseaseService.java`

사용자의 질환 목록을 돌려준다.

| 이름 | 하는 일 |
|---|---|
| `getUserDisease()` | 사용자 한 명의 질환 목록 |

#### `back-test/disease/controller/DiseaseControllerTest.java` · 질환 — 시험

질환 목록 API (@WebMvcTest).

- 주의: 지금 실패한다 (시험용 스프링 환경이 뜨지 않음)

### 공통 (31)

#### `back/global/common/llm/LLMServiceException.java` · 공통(LLM)

LLM 호출 실패 예외. 어느 프롬프트였는지 함께 남긴다.

#### `back/global/common/llm/parser/LLMResponseParseException.java` · 공통(LLM)

LLM 응답을 JSON으로 못 읽었을 때의 예외. 원래 응답을 함께 남긴다.

#### `back/global/common/llm/parser/LLMResponseParser.java` · 공통(LLM)

LLM 응답에서 JSON 부분만 꺼내 객체로 바꾼다 (코드 블록 표시, 앞뒤 말 제거).

- 연결: LLMServiceFacade

#### `back/global/common/llm/prompt/LLMServiceFacade.java` · 공통(LLM)

프롬프트를 만들고 LLM(Groq)을 부른 뒤 응답을 객체로 바꾸는 한 곳. 재시도·실패 시 null 버전이 있다.

- 연결: GroqLLMServiceImpl, LLMResponseParser. 쓰는 곳: OcrAnalysisService(옛 방식), WebProductSearcher(인터넷 검색 행 나누기), LLMUnitConverter

#### `back/global/common/llm/prompt/PromptTemplate.java` · 공통(LLM)

프롬프트 템플릿이 지켜야 할 모양 (만들기, 이름, 필요한 값 검사).

#### `back/global/common/text/TextNormalizer.java` · 공통(글자 정리)

비교용으로 글자를 정리한다 (공백·기호 제거, 소문자).

- 연결: IUConverter, SimilarityCalculator

#### `back/global/config/AsyncConfig.java` · 공통(설정)

비동기 작업용 스레드 풀 두 개 (LLM·병렬 분석용, 일반용).

- 연결: OcrAnalysisService(옛 방식 병렬 처리)
- 주의: 풀 크기(8, 4)가 코드에 박혀 있다

#### `back/global/dto/ApiResponse.java` · 공통(응답)

모든 API 응답의 겉모양 {success, data, message}.

| 이름 | 하는 일 |
|---|---|
| `success()` | 데이터 없는 성공 응답 |

#### `back/global/dto/ErrorResponse.java` · 공통(응답)

오류 응답의 겉모양 {success:false, error:{code, message}}.

| 이름 | 하는 일 |
|---|---|
| `of()` | 오류 코드로 오류 응답을 만든다 |

#### `back/global/exception/BusinessException.java` · 공통(오류)

화면에 보여 줄 오류. ErrorCode 하나를 담는다.

- 연결: GlobalExceptionHandler가 응답으로 바꾼다

#### `back/global/exception/ErrorCode.java` · 공통(오류)

오류 코드·문구·HTTP 상태 목록. 화면은 code로 판단한다.

#### `back/global/handler/GlobalExceptionHandler.java` · 공통(오류)

예외를 오류 응답으로 바꾼다. 요청 제한은 Retry-After를 붙이고, 끊긴 연결은 조용히 넘긴다.

| 이름 | 하는 일 |
|---|---|
| `handleBusiness()` | BusinessException을 그 오류 코드 응답으로 |
| `handleTooMany()` | 요청 제한 초과를 429와 남은 초로 |
| `handleBadRequest()` | 잘못된 요청 형식을 400으로 |
| `handleNotFound()` | 없는 주소를 404로 |
| `handleException()` | 그 밖의 예외를 500으로 (끊긴 연결은 로그만) |

#### `back/global/llm/service/GroqLLMServiceImpl.java` · 공통(LLM)

Groq(OpenAI 호환 API)를 부른다. 첫 모델이 실패하면 예비 모델로 다시 부른다.

- 연결: LLMServiceFacade. 설정 groq.api.key, groq.model.primary/fallback

| 이름 | 하는 일 |
|---|---|
| `query()` | 기본 온도로 LLM을 부른다 |
| `query()` | 첫 모델, 실패하면 예비 모델로 부른다 |
| `callModel()` | 모델 하나에 요청을 보내 답 글자를 꺼낸다 |

#### `back/global/llm/service/LLMService.java` · 공통(LLM)

LLM 호출의 모양 (프롬프트를 주면 답 글자).

#### `back/global/ratelimit/RateLimiter.java` · 공통(요청 제한)

사용자·계정별 토큰 버킷으로 요청을 제한한다. 서버 한 대의 메모리 안에서만 센다.

- 연결: AnalyzeController(분석·성분표 5개/10초), AuthController(로그인 10개/30초), ProductController(제품 찾기 3개/20초)

| 이름 | 하는 일 |
|---|---|
| `check()` | 버킷에서 하나를 쓰고, 비었으면 남은 초와 함께 429를 던진다 |
| `dropIdle()` | 1분마다 가득 찬(오래 안 쓴) 버킷을 지운다 (스케줄러) |

#### `back/global/ratelimit/TokenBucket.java` · 공통(요청 제한)

토큰 버킷 하나. capacity만큼 몰아 쓸 수 있고 refill마다 하나씩 다시 찬다.

| 이름 | 하는 일 |
|---|---|
| `tryTake()` | @return 0이면 통과, 아니면 다시 시도할 때까지 남은 초 |
| `isFull()` | 가득 찬 버킷은 새로 만든 것과 같으므로 버려도 된다 |

#### `back/global/ratelimit/TooManyRequestsException.java` · 공통(요청 제한)

요청 제한 초과. 다시 시도할 때까지 남은 초를 담는다.

#### `back/global/util/ResponseUtil.java` · 공통(응답)

성공·오류 응답을 만드는 도우미.

| 이름 | 하는 일 |
|---|---|
| `ok()` | 데이터를 담은 성공 응답 |
| `ok()` | 데이터 없는 성공 응답 |
| `okWithCookies()` | 쿠키를 붙인 성공 응답 (데이터 없음) |
| `okWithCookies()` | 데이터와 쿠키를 붙인 성공 응답 |
| `error()` | 오류 코드 응답 |

#### `back/YaksokApplication.java` · 공통(시작)

스프링 부트 앱의 시작점. 스케줄링(알림)과 ShedLock을 켠다.

| 이름 | 하는 일 |
|---|---|
| `main()` | 서버를 띄운다 |

#### `back-test/global/ratelimit/TokenBucketTest.java` · 공통(요청 제한) — 시험

토큰 버킷이 몰아 쓰기와 다시 차기를 지키는지.

#### `back-test/YaksokApplicationTests.java` · 공통 — 시험

스프링 환경이 뜨는지만 본다.

- 주의: 지금 실패한다 (시험용 DB·설정 없음)

#### `front/app/AstryxRoot.tsx` · 화면 공통

Astryx 부품에 약속 테마와 밝은·어두운 모드를 입힌다

- 연결: contexts/ThemeContext, astryx-themes.ts, app/layout.tsx

#### `front/app/layout.tsx` · 화면 공통

모든 화면의 뼈대. 테마, 일정·리포트 상태, 알림 토스트, 아래 탭을 감싼다

- 연결: AstryxRoot, ScheduleProvider, ReportProvider, NotificationManagerEnhanced, layout/AppContainer

| 이름 | 하는 일 |
|---|---|
| `RootLayout` | 모든 화면을 감싸는 최상위 틀 |

#### `front/components/common/PageTransition.tsx` · 화면 공통

화면이 바뀔 때 살짝 움직이는 효과

- 연결: app/layout.tsx

| 이름 | 하는 일 |
|---|---|
| `PageTransition` | 화면 전환 효과로 감싼다 |

#### `front/components/SubPageHeader.tsx` · 화면 공통

뒤로 가기 버튼이 있는 하위 화면 머리

#### `front/constants/colors.ts` · 화면 공통

예전 색 상수

- 주의: 어디서도 쓰지 않는다. 색은 약속 테마가 정한다

#### `front/contexts/ThemeContext.tsx` · 화면 공통

밝은·어두운 모드를 기억하고 나눠 준다

- 연결: AstryxRoot, MyPageScreen(바꾸는 버튼)

| 이름 | 하는 일 |
|---|---|
| `ThemeProvider` | 모드 상태를 화면 전체에 나눠 준다 |
| `setTheme` | 모드를 정하고 기억한다 |
| `toggleTheme` | 밝은·어두운 모드를 바꾼다 |
| `useTheme` | 지금 모드를 읽는 훅 |

#### `front/layout/AppContainer.tsx` · 화면 공통

화면 폭을 모바일 틀로 맞추고 아래 탭을 붙인다

| 이름 | 하는 일 |
|---|---|
| `AppContainer` | 모바일 틀 |

#### `front/layout/BottomTabBar/index.tsx` · 화면 공통

아래 탭 (홈, 내 영양제, 찍기, 알림, 나)

| 이름 | 하는 일 |
|---|---|
| `BottomTabBar` | 아래 탭 |

#### `front/lib/axios.ts` · 화면 공통

쿠키를 함께 보내는 axios. 401이면 로그인 화면으로 보낸다

#### `frontend/tools/visual/diff.py` · 화면 비교 (개발 도구)

두 캡처 폴더를 픽셀 단위로 견준다

### 안 쓰는 코드 (6)

#### `back/analyze/dto/ProductMatchResult.java` · (안 쓰임) 옛 제품 맞추기

제품 맞추기 중간 결과를 담던 그릇.

- 주의: 어디에서도 쓰지 않는다 (FEATURES.md 문제 목록)

#### `back/global/common/text/SimilarityCalculator.java` · (안 쓰임) 문자열 유사도

레벤시타인·자로-윙클러 유사도 계산.

- 주의: 어디에서도 쓰지 않는다 (FEATURES.md 문제 목록)

#### `back/notification/dto/NotificationLogRequest.java` · (안 쓰임) 알림 기록 요청

알림 기록 요청 그릇.

- 주의: 어디에서도 쓰지 않는다 (FEATURES.md 문제 목록)

#### `back/notification/infrastructure/fcm/sender/FcmTokenProvider.java` · (안 쓰임) 푸시 토큰

내용이 없는 빈 클래스다.

- 주의: 지워도 된다 (FEATURES.md 문제 목록)

#### `back/product/service/ProductMatchingService.java` · (안 쓰임) 옛 제품 맞추기

제품명으로 DB를 찾고 없으면 LLM으로 만들던 옛 서비스.

- 주의: 어디에서도 쓰지 않는다 (FEATURES.md 문제 목록)

| 이름 | 하는 일 |
|---|---|
| `findProductDetails()` | 제품명으로 상세를 찾는다 (없으면 LLM) |
| `findProductInDb()` | 이름 그대로, 아니면 부분 일치로 찾는다 |
| `fetchAndSaveProductFromLlm()` | LLM으로 제품·성분을 만들어 저장한다 |
| `saveProductToDb()` | LLM 결과를 제품으로 저장한다 |
| `toProductDetailResponse()` | 제품을 상세 응답으로 |

#### `back-test/global/init/IngredientLoadingTest.java` · (안 쓰임) 옛 성분 적재 — 시험

주석 처리된 옛 성분 적재를 시험하던 것.

- 주의: 지금 실패한다

### 머리 설명이 없는 파일

통째로 주석 처리된 파일이다. 지울지 정해야 한다 (위 "알려진 문제").

- `back/global/common/matching/MatchResult.java`
- `back/global/common/matching/MatchingContext.java`
- `back/global/common/matching/MatchingFailedException.java`
- `back/global/common/matching/MatchingStrategy.java`
- `back/global/init/DiseaseDataLoader.java`
- `back/global/init/IngredientDataLoader.java`
- `back/global/init/ProductDataLoader.java`
- `back/global/init/ProductIngredientDataLoader.java`
- `back/ingredient/dto/UnitConversionResultDto.java`
- `back/ingredient/service/IngredientNormalizationService.java`
- `back/ingredient/service/IngredientUnitConversionService.java`
- `back/ingredient/util/IngredientUnitConverter.java`
- `back-test/NotificationFlowTest.java`

### 도구가 만드는 파일

Astryx 테마 도구(`npx astryx theme`)가 만든다. 손으로 고치지 않는다.

- `front/astryx-themes.ts`
- `front/themes/yaksok/yaksok.css.d.ts`
- `front/themes/yaksok/yaksok.d.ts`
- `front/themes/yaksok/yaksok.variants.d.ts`
- `front/themes/yaksok/yaksokTheme.ts`

<!-- 파일별 목록: 자동 생성 끝 -->
