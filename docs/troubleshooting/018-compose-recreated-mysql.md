# 018. AI 서버만 바꾸려 했는데 운영 MySQL이 내려갔다 — compose 버전 차이

| 항목 | 내용 |
|---|---|
| 날짜 | 2026-11-29 |
| 분야 | 인프라 |
| 관련 | PR #16, [배포 설정](../../deploy/README.md) |

[목록으로](./README.md)

## 증상

2026-11-29 새 AI 서버로 바꾸려고 서버에서 `docker compose up -d --build yaksok-fastapi yaksok-back`을 실행했다. 같은 서버의 다른 서비스와 같이 쓰는 `mysql-db`가 "Recreate"에 들어가 멈췄고, 이름 충돌로 새 컨테이너도 뜨지 못했다. 약 2~3분 동안 MySQL을 쓰는 서비스 3개가 DB에 붙지 못했다.

## 추적

MySQL의 이미지 ID와 compose 설정 해시는 그대로였다. 다른 점은 compose 버전이었다: 운영 컨테이너는 Jenkins 쪽 compose v5.8.0이 만들었고, 서버 셸의 compose는 v5.1.3이었다. 백엔드가 `depends_on: db-mysql`이라 의존 서비스까지 다시 맞추려 했다.

## 해결

바로 `docker start mysql-db`와 옛 AI 서버로 되돌리고, 반쯤 만들어진 컨테이너를 지웠다. 다른 서비스의 DB 연결이 다시 UP인 것을 확인했다. 그 뒤 `--dry-run`으로 MySQL을 건드리지 않는 것을 본 다음 `docker compose up --no-deps -d yaksok-fastapi yaksok-back`으로 전환했다.

## 교훈

공유 서버에서 서비스 하나를 바꿀 때는 `--no-deps`를 붙이고, 먼저 `--dry-run`으로 무엇이 다시 만들어지는지 본다. 이 규칙을 [deploy/README.md](../../deploy/README.md)와 작업 규칙(CLAUDE.md)에 적었다.
