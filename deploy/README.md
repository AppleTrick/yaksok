# 운영 배포 설정

운영 서버(ARM 2코어, `/home/ubuntu/project`)의 약속 설정을 git에 남기는 곳이다. 서버 폴더는 git이 아니고 다른 서비스와 함께 쓴다.

| 파일 | 내용 |
|---|---|
| `docker-compose.yaksok.yml` | 서버 `docker-compose.yml` 중 약속 서비스 3개 (그대로 옮김) |
| `env/*.env.example` | 서버 `apps/yaksok/**/.env`의 변수 이름과 설명. **값은 넣지 않는다** |

## 바꾸는 순서

1. 이 폴더(또는 코드·Dockerfile)를 PR로 고친다.
2. 머지한다. 코드는 Jenkins가 바로 빌드·배포한다 (`git pull` → `docker compose up -d --build yaksok-back yaksok-fastapi yaksok-front`).
3. compose·.env 변경은 서버 파일에 같은 내용을 옮긴다. 옮기기 전에 `cp <파일> <파일>.bak-<날짜>`로 백업한다.
4. 운영에서 확인한다 (로그인, 사진 분석, 화면).
5. 확인이 끝난 뒤에 서버의 옛 이미지·백업을 지운다.

서버에서 먼저 고치고 나중에 적지 않는다. 적지 않으면 다음 사람이 덮어쓴다.

## 2026-11-29 바뀐 것

- `yaksok-fastapi`: `traefik.enable=false`. AI 서버를 밖으로 내보내지 않는다 (백엔드는 도커 안쪽 주소로 부른다)
- 백엔드 `.env`: Groq 모델 `openai/gpt-oss-120b` / `openai/gpt-oss-20b`, Firebase·카카오 관련 값 비움 (운영에서 꺼 둠)
- `yaksok-fastapi`: 새 AI 서버로 전환 (`onnx.Dockerfile`, 동시 2, 연산 스레드 1, CPU 1.5, 메모리 1.5GB, `/ready` healthcheck). 백엔드 `FASTAPI_URL`은 `/ai/v1/analyze3`. 측정 근거: [부하 시험 리포트 5절](../docs/report/LOAD_TEST_REPORT.md)
