# 약속 백엔드

API, 알림, 데이터를 맡는 Spring Boot 서버. 전체 구조는 [시스템 아키텍처](../../docs/ARCHITECTURE.md).

## 하는 일

| 도메인 | 내용 |
|---|---|
| `analyze` | 사진을 AI 서버로 보내고 결과 정리. 후보를 DB에서 찾아 내 섭취량과 합친 성분별 상태(안전/상한 넘음/상한 모름)와 하루 상한(`maxAmount`)을 돌려준다 |
| `notification` | 매분 스케줄러(ShedLock), SSE/FCM 라우팅, 묶음 발송, 10분 간격 최대 3회, 요일, 방해금지 ([알림 리포트](../../docs/report/NOTIFICATION_REPORT.md)) |
| `product` `intake` `ingredient` | 제품·성분, 내 영양제, 오늘 먹을 것 |
| `user` `auth` | 이메일 로그인, JWT 쿠키, 내 정보 (카카오 로그인은 구현만 있고 쓰지 않음) |
| `global` | 보안, 요청 제한(토큰 버킷), LLM 호출, 공통 |

AI 서버 호출은 Resilience4j 서킷 브레이커로 감싼다. 장애를 빈 결과로 숨기지 않고 "분석 서버를 쓸 수 없음"으로 알린다.

## 기술

Java 17 · Spring Boot 3.5 · Spring Data JPA · MySQL · Spring Security(JWT, 카카오 OAuth2) · SSE · Firebase Admin · Resilience4j · ShedLock · Micrometer(Prometheus) · Gradle

## 실행

```bash
./gradlew bootRun
```

| 환경변수 | 필수 | 설명 |
|---|---|---|
| `JWT_SECRET` | ✓ | 없거나 공개된 예시값이면 서버가 시작하지 않는다 |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | | 기본값은 로컬 MySQL |
| `FASTAPI_URL` | | AI 서버 주소. 기본 `…/ai/v1/analyze2`(옛 경로). 새 경로는 `…/ai/v1/analyze3` |
| `FRONTEND_URL`, `KAKAO_CLIENT_ID`, `KAKAO_CLIENT_SECRET`, `KAKAO_REDIRECT_URI` | 변수는 있어야 함 | 카카오 로그인용. 쓰지 않으므로 운영은 빈 값. 기본값이 없어 변수 자체가 없으면 서버가 시작하지 않는다 |
| `GROQ_API_KEY`, `GROQ_MODEL_PRIMARY`, `GROQ_MODEL_FALLBACK` | | 옛 분석 경로의 성분 정제. 모델 기본값 `openai/gpt-oss-120b` / `openai/gpt-oss-20b` |
| `FIREBASE_CREDENTIALS_PATH` | | 푸시. 쓰지 않으므로 운영은 빈 값. 비어 있거나 파일이 없으면 경고만 남기고 끈다 |
| `TEST_LOGIN_ENABLED` | | `true`일 때만 시험 로그인이 열린다 |

## 테스트

```bash
./gradlew test
```

48개 중 17개가 실패한다. 모두 테스트용 스프링 환경을 띄우지 못해 생기는 실패이고, 배포 이미지는 `-x test`로 건너뛴다. 고쳐야 할 일이다.

## 참여

박종현 · 하윤철 · 김태희 · 박창희
