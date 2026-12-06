# 약속 (Yak-Sok)

![약속 화면: 홈, 사진 분석 결과, 영양제 리포트, 알림, 내 영양제](./docs/assets/screens.png)

> 영양제 병을 찍으면 제품을 찾아 주고 지금 먹는 것과 합쳐 하루에 너무 많이 먹지 않는지 알려 주는 앱

써 보기: https://yaksok.changhee.dev

## 프로젝트 소개

영양제를 두세 가지만 먹어도 같은 성분이 겹친다. 종합비타민에도, 따로 먹는 비타민 D에도, 칼슘제에도 비타민 D가 들어 있는 식이다. 라벨을 하나씩 읽어 단위를 맞추고 더해 보는 사람은 드물다.

약속은 이 계산을 대신한다. 병을 찍으면 식약처 제품 목록에서 이름을 찾는다. 지금 먹는 영양제와 합친 하루 양을 식약처 기준과 2025 한국인 영양소 섭취기준에 견줘 넘는 성분을 알려 준다. 먹을 시간이 되면 알림도 보낸다.

## 프로젝트 기간

| 기간 | 단계 | 한 일 |
|---|---|---|
| 2026.01 ~ 2026.02 | SSAFY 6인 팀 프로젝트 | 기획, 화면, API, 병 찾기 모델, 알림 |
| 2026.03 ~ 2026.06 | 운영 | LLM 교체, 사진 올리기 오류 수정, OCR이 ARM 서버에서 죽는 문제 분석 |
| 2026.11 ~ 지금 | 개선 | AI 서버를 다시 만들고 과다 섭취 계산을 바로잡음. DB에 없는 제품 찾기, 디자인 시스템, 문서 정리 |

## 주요 기능

### 1. 찍어서 찾기

사진에서 영양제 병과 상자를 찾고 라벨 글자를 읽어, 식약처 제품 3만 9천여 개 가운데 이름이 맞는 것을 고른다. 확실하지 않으면 후보를 보여 주고 사람이 고르게 한다. 외부 API 없이 서버 안에서만 돈다.

- 쓴 기술: YOLO11(ONNX Runtime), RapidOCR(PP-OCRv5 한국어), FastAPI, 두 글자 조각 색인으로 제품 이름 맞추기
- 자원 지키기: 사용자별 요청 제한(토큰 버킷), AI 서버 동시 처리 제한(넘치면 503), 백엔드의 서킷 브레이커

### 2. 하루 양 확인

고른 제품과 지금 먹는 영양제의 성분을 하루 먹는 양으로 맞춰 더한다. 식약처가 정한 기능성 원료 범위를 넘으면 주의, 몸에 해로울 수 있는 상한섭취량을 넘으면 위험으로 알린다. 상한섭취량은 성별과 나이에 따라 다르게 본다.

- 쓴 기술: Spring Boot, JPA, MySQL
- 데이터: 식품안전나라 기능성 원료(I2710), 2025 한국인 영양소 섭취기준(보건복지부)

### 3. 모르는 제품 찾기

우리 DB에 없는 제품은 식약처에 바로 묻는다. 거기에도 없으면 인터넷에서 찾고 그렇다고 표시한다. 성분표 사진을 찍어 직접 등록할 수도 있다. 이때는 읽은 숫자를 사람이 확인한 뒤 그 사람의 제품에만 저장한다.

- 쓴 기술: 식품안전나라 Open API(C003), NAVER API HUB 웹문서 검색, Groq LLM(글에서 성분 줄만 나눔), 성분 사전 매칭

### 4. 제때 알림

정한 시각과 요일에 알린다. 먹지 않으면 10분 뒤에 다시 알린다. 방해금지 시간에는 울리지 않는다.

- 쓴 기술: SSE(앱을 연 동안), Spring 스케줄러와 ShedLock(서버가 여러 대여도 한 번만), Firebase FCM(구현돼 있고 운영에서는 꺼 둠)

## 화면 구성

### 사진 분석에서 리포트까지

| 분석 결과와 후보 고르기, 리포트 (2.5배속) | 리포트의 성분별 하루 양 |
| :---: | :---: |
| <img src="./docs/assets/gif/scan.gif" width="300"> | <img src="./docs/assets/screens/report.png" width="300"> |

분석 장면은 2.5배 빠르게 줄였다.

### 모르는 제품

| 이름으로 찾아보기 (인터넷에서 찾은 정보) | 성분표 사진으로 등록 |
| :---: | :---: |
| <img src="./docs/assets/gif/lookup.gif" width="300"> | <img src="./docs/assets/gif/label.gif" width="300"> |

### 매일 쓰는 화면

| 홈 | 알림 | 내 영양제 |
| :---: | :---: | :---: |
| <img src="./docs/assets/screens/home.png" width="250"> | <img src="./docs/assets/screens/reminders.png" width="250"> | <img src="./docs/assets/screens/supplements.png" width="250"> |

## 풀어낸 문제

2026년 11월부터 다시 고치며 부딪친 문제 가운데 네 가지를 골랐다. 26건 전체는 [트러블슈팅](./docs/troubleshooting/README.md)에 문제마다 파일 하나로 있다.

### 1. 외부 API 없이 사진 분석하기

프로젝트 때 AI 서버는 병 찾기(YOLO, PyTorch)와 글자 읽기(PaddleOCR)를 한 프로세스에서 돌렸고 사진 한 장에 10초가 넘게 걸렸다. 그래서 운영에서는 이 방식 대신 Google Vision과 Gemini를 부르고 있었다. 느린 이유를 다시 재현해 보니 PyTorch와 Paddle이 같은 이름의 DLL(`libiomp5md.dll`)을 서로 다른 버전으로 들고 있었다. 이 충돌을 피하려고 요청마다 새 프로세스를 띄우던 우회 코드가 원인이었다 ([009](./docs/troubleshooting/009-yolo-paddle-dll-subprocess.md)). YOLO와 OCR을 ONNX 실행기 하나로 다시 만들자 같은 PC에서 10.5초가 1.6초로 줄었고 이미지는 12GB에서 1.2GB가 됐다.

운영 서버(ARM 2코어)에서는 k6로 옛 방식과 같은 조건으로 쟀다. AI 서버만 보면 일을 Google에 넘기는 옛 방식이 더 빨랐다 ([017](./docs/troubleshooting/017-wrong-speed-comparison.md)). 그래도 새 방식으로 바꿨다. 유료 API와 키가 필요 없다. 요청 중에 LLM이 성분을 지어내 저장하던 일도 사라졌다. 사람이 몰리면 받는 양을 정해 두고 넘치는 요청은 503으로 돌려보낸다. 지금 앱에서 사진 한 장은 5.4초가 걸리고 동시에 두 명까지 10초 안에 끝난다.

정확도는 아직 부족하다. 이름이 보이는 실제 사진 18장에서 정답은 8장이었다. 그래서 확신이 없으면 이름을 정하지 않고 사람에게 고르게 했다 ([AI 분석 리포트](./docs/report/AI_ONNX_REPORT.md)).

### 2. 과다 섭취 계산 바로잡기

경고가 들쭉날쭉해서 계산을 처음부터 다시 봤더니 세 군데가 틀려 있었다.

- 같은 "상한" 칸에 몸에 해로운 양의 기준과 건강기능식품 한 제품의 허용 범위가 섞여 있었다. 둘을 주의와 위험 두 단계로 나눴다. 출처 없는 값이 절반이던 코드 속 기준표는 2025 한국인 영양소 섭취기준으로 바꿨다 ([020](./docs/troubleshooting/020-upper-limit-mixed-standards.md)).
- 제품 성분 12만 4천 줄 가운데 22%의 단위가 달랐다. ㎍와 μg가 따로 더해지고 600mg이 2g과 그대로 견줘졌다. 단위를 맞췄고 맞출 수 없는 줄은 계산에서 뺐다 ([021](./docs/troubleshooting/021-ingredient-unit-mismatch.md)).
- 하루 세 번 먹는 제품을 한 번 양으로 세고 있었다. 144개 제품을 하루 양으로 고쳤다. 성분량이 어느 기준인지도 화면에 보여 준다 ([022](./docs/troubleshooting/022-per-serving-vs-daily.md)).

### 3. DB에 없는 제품을 추측하지 않고 찾아오기

처음에는 DB에 없는 제품이면 LLM이 성분을 짐작해 모두가 쓰는 DB에 넣었다. 틀린 숫자가 다른 사람의 계산에까지 섞이는 구조였다. 이제는 식약처 실시간 조회, 인터넷 검색 순서로 찾고 성분 이름은 성분 사전으로만 맞춘다. LLM은 글에서 성분 줄을 나누는 데만 쓴다. 원문에 그대로 있는 줄만 받는다.

시험하다가 다른 회사 제품을 같은 제품으로 고르는 일이 나와서 숫자와 브랜드까지 맞아야 같은 제품으로 보게 했다 ([023](./docs/troubleshooting/023-wrong-product-match.md)). 큰 판매 사이트는 봇 확인을 걸어 페이지를 주지 않는데, 이를 우회하지 않고 검색 결과의 제목과 설명에서 읽는다 ([024](./docs/troubleshooting/024-web-page-bot-check.md), [제품 찾기 리포트](./docs/report/PRODUCT_LOOKUP_REPORT.md)).

### 4. 여러 서비스가 함께 도는 서버에서 배포하기

약속은 다른 서비스와 MySQL을 같이 쓰는 서버에서 돈다. AI 서버 하나만 바꾸려고 compose를 돌렸다가 공유 MySQL이 다시 만들어지며 세 서비스가 2~3분 멈췄다. 서버 셸과 Jenkins의 compose 버전 차이가 원인이었다. 바로 되돌린 뒤 서비스 하나만 바꿀 때는 `--no-deps`를 붙이고 먼저 `--dry-run`으로 무엇이 다시 만들어지는지 보는 규칙을 만들었다 ([018](./docs/troubleshooting/018-compose-recreated-mysql.md)). 배포를 확인할 때도 코드를 받았는지보다 컨테이너가 새로 떴는지를 본다 ([025](./docs/troubleshooting/025-deploy-checked-too-early.md)).

## 산출물

### 시스템 구조

![약속 운영 구성: 사용자, Cloudflare, Traefik, 웹 앱, API 서버, AI 서버, MySQL, 식약처 API, NAVER 검색, Groq](./docs/assets/architecture.png)

화면은 Next.js, API는 Spring Boot, 사진 분석은 따로 떨어진 FastAPI 서버가 맡는다. 분석이 CPU를 많이 써도 로그인이나 알림이 느려지지 않게 하려고 나눴다. AI 서버는 밖으로 열지 않고 백엔드만 부른다. 흐름은 [시스템 아키텍처](./docs/ARCHITECTURE.md)에 자세히 있다.

### DB 구조

![약속 DB 구조 (ERD)](./docs/assets/erd.png)

가운데는 내 영양제(`user_product`)다. 제품, 제품별 성분, 성분 사전, 상한섭취량은 모두가 같이 쓰고 알림과 복용 기록은 사용자마다 따로다. DB에 없는 제품의 성분은 사람이 확인한 값만 그 사용자 것으로 둔다(`user_product_ingredient`).

### 그 밖의 문서

- [기능 지도](./docs/FEATURES.md): 기능마다 지금 어디까지 되는지, 맡은 파일, 알려진 문제
- [AGENT.md](./AGENT.md): AI 코딩 에이전트와 어떻게 일했는지, 실수를 규칙으로 만든 과정
- [변경 이력](./docs/history/README.md): 프론트, 백엔드, 인프라, 보안, 디자인별 기록
- [개발 여정](./docs/DEVELOPMENT_HISTORY.md): 프로젝트 기간부터 지금까지 왜 그렇게 했는지
- 보고서: [AI 분석](./docs/report/AI_ONNX_REPORT.md), [부하 시험](./docs/report/LOAD_TEST_REPORT.md), [제품 찾기](./docs/report/PRODUCT_LOOKUP_REPORT.md), [성분표 등록](./docs/report/UNKNOWN_PRODUCT_REPORT.md), [알림](./docs/report/NOTIFICATION_REPORT.md), [디자인](./docs/report/DESIGN_REPORT.md), [데이터 파이프라인](./DataPipeLine/PROJECT_REPORT.md)

## 기술 스택

| 영역 | 기술 |
|---|---|
| 화면 | Next.js 16, React 19, TypeScript, [Astryx](https://github.com/meta/astryx), PWA |
| API | Spring Boot 3.5, Java 17, JPA, MySQL, Spring Security(JWT), SSE, Resilience4j, ShedLock |
| AI 서버 | FastAPI, YOLO11, ONNX Runtime, RapidOCR(PP-OCRv5 한국어) |
| 인프라 | Docker Compose, Jenkins, Traefik, Cloudflare, k6 |
| 데이터 | 식품안전나라 건강기능식품 품목제조신고·기능성 원료(I2710)·C003, 2025 한국인 영양소 섭취기준 |

## 시작하기

```bash
# 화면 (http://localhost:3000)
cd frontend && npm ci && npm run dev

# API (MySQL과 JWT_SECRET 같은 환경변수가 필요하다: backend/yaksok/README.md)
cd backend/yaksok && ./gradlew bootRun

# AI 서버 (외부 API 없음, 모델 파일이 필요하다: fastapi/README.md)
cd fastapi && pip install -r requirements-onnx.txt && uvicorn app.main_onnx:app --port 8000
```

## 팀

SSAFY 팀 프로젝트(2026년 1~2월). 팀장 박창희, 팀원 하윤철, 박종현, 이유정, 허승, 김태희.
