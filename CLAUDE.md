# 약속 작업 규칙

## 프론트엔드 화면 작업

**화면(`frontend/`)을 만들거나 고칠 때는 반드시 `frontend/DESIGN.md`와 `frontend/AGENTS.md`(Astryx 안내)를 먼저 읽고 따른다.**

- 부품은 Astryx(`@astryxdesign/core`)를 쓴다. 사용법은 `npx astryx component <이름>`으로 확인한다.
- 색, 글자 크기, 굵기, 모서리는 약속 테마(`frontend/themes/yaksok`)가 정한다. `#hex`, `rgba()`, 숫자 크기를 새로 직접 쓰지 않는다. 한 종류의 부품을 바꾸는 일은 테마 편집기로 한다.
- `100vh`, `480px` 같은 틀 값 대신 `DESIGN.md`의 "화면 틀" 토큰을 쓴다.
- 화면을 바꾸면 "크기 검사"(`tools/visual/responsive.cjs`)와 "화면 비교"를 돌리고, `npx astryx doctor --built .`이 실패 없이 끝나야 한다.
- 옮기기(화면 그대로)와 값 바꾸기(화면이 달라짐)를 한 커밋에 섞지 않는다.

## PR

- `.github/pull_request_template.md` 양식을 따른다.
- `master`에 머지하면 Jenkins가 바로 운영에 배포한다. "배포 전 확인"을 비워 두지 않는다.

## 운영 서버

- 서버에서 compose를 돌릴 때는 `--no-deps`와 먼저 `--dry-run` (같은 서버의 공유 MySQL이 다시 만들어진 적이 있다, 트러블슈팅 #18).
- DB 데이터(적재, 시연 데이터)는 git에 넣지 않고 운영 서버에서 직접 넣는다.
- 운영 서버 파일(compose, .env)을 직접 고치지 않는다. `deploy/`를 PR로 먼저 고치고 → 머지·배포 → 운영 확인 → 서버에 옮기고 옛것을 정리한다. 비밀 값은 git에 넣지 않는다.

## 문서

- 문서 지도는 루트 `README.md`의 "문서" 표다. 새 문서를 만들면 거기에 넣는다.
- 오래 남길 결과는 `docs/report/`, 하지 않은 일의 설계는 `docs/plan/`, 날짜별 작업 내역은 `docs/history/`, 문제별 원인과 수정은 `docs/TROUBLESHOOTING.md`.
- 운영에 올라간 것과 코드에만 있는 것을 구분해 쓴다. 숫자에는 어디서 어떻게 쟀는지 붙인다.
- 아직 고치지 않은 보안 약점, 비밀 값, 개인정보, 남의 사진은 저장소 문서에 쓰지 않는다.
- 지난 기록은 지우지 말고 맨 위에 "그 시점 기록"이라고 표시한다.

