# 디자인 변경 이력

디자인 시스템, 테마, 글꼴, 화면 틀을 다룬다. 양식과 쓰는 법은 [README](./README.md)에 있다. 최신 항목이 위다. 자세한 이유와 결과는 [디자인 리포트](../report/DESIGN_REPORT.md)에 있다.

## 2026-12-07 · 영양제 아이콘: 색 하나, 모양으로 구분 (PR #38)

- 무엇을: 영양제 아이콘 바탕과 색을 주황 한 가지(`--color-background-orange`, `--color-icon-orange`)로 맞추고 여섯 색 CSS를 지웠다. 구분은 모양으로 한다.
- 왜: 뜻 없는 여섯 가지 색이 한 화면에 섞여 이질감이 컸다.
- 어디서: `features/my-supplements/supplements.css`, `icons.tsx`
- 확인: 화면 비교, 크기 검사
- 관련: [프론트 같은 날 항목](./frontend.md)
- 남은 것: 없음

## 2026-11-28 · 운영에서 빠진 색과 한글 글꼴 (PR #10)

- 무엇을: 크림색 바탕, AI 보라, 24px 모서리, 한글 Pretendard가 운영에 보이게 고쳤다. 먹을 약이 없는데 "다 지켰어요"가 뜨던 것도 고쳤다.
- 왜: 테마 복사본을 손으로 고쳐 편집기가 복사를 멈췄다. 라틴 전용 글꼴이 한글 글꼴을 가로막았다.
- 어디서: `src/themes/yaksok`, `app/layout.tsx` 글꼴 순서, `tools/astryx-check.cjs`
- 확인: 브라우저가 칠한 값을 숫자로 비교 (바탕 `rgb(241,241,241)`에서 `rgb(251,246,240)`)
- 관련: [트러블슈팅 013](../troubleshooting/013-theme-copy-stopped.md), [014](../troubleshooting/014-pretendard-hangul-missing.md)
- 남은 것: 없음

## 2026-11-28 · Astryx 디자인 시스템과 방향 A (PR #9)

- 무엇을: 모든 화면을 Astryx 부품으로 다시 짰다. 따뜻한 루틴과 AI 신호(방향 A)를 입혔다. 크림색 바탕, 신호등 상태색, AI 보라, 떠 있는 탭바다.
- 왜: 부품만 바꾸면 "정돈된 관리 도구"에 머물러, 앱의 강점인 AI 분석과 안전 확인이 드러나지 않았다. 시안 세 개 중 A로 정했다.
- 어디서: `frontend/themes/yaksok`, 전 화면, 옛 부품 삭제
- 확인: 화면 17개 밝은·어두운 오류 0건, 7가지 크기 검사, `astryx doctor` 실패 0
- 관련: [프론트 같은 날 항목](./frontend.md)
- 남은 것: 이번 주 연속 기록은 날짜별 복용 기록 표가 필요하다 ([TODO](../TODO.md))

## 2026-11-28 · 화면 틀 토큰 (PR #8)

- 무엇을: 앱 폭, 좌우 여백, 탭바 높이, 아래 안전 영역, 화면 높이를 토큰으로 정했다. 좁은 폭, 휴대폰 가로, 태블릿에서 값이 바뀐다.
- 왜: `100vh`와 `480px`를 화면마다 직접 써서 기기마다 깨졌다.
- 어디서: `frontend/src/styles/tokens.css`, `DESIGN.md` "화면 틀", `CLAUDE.md` 크기 검사 규칙
- 확인: 7가지 크기 검사
- 관련: [프론트 같은 날 항목](./frontend.md)
- 남은 것: 없음

## 2026-11-28 · 디자인 토큰 v1과 화면 비교 (PR #6)

- 무엇을: 글자 크기, 굵기, 모서리, 상태 색에 이름을 붙였다. 화면 17개를 밝은·어두운 모드로 찍어 픽셀로 견주는 도구를 만들었다.
- 왜: 색 145가지, 글자 크기 38가지, 모서리 23가지가 섞여 있었다.
- 어디서: `tokens.css`, `frontend/DESIGN.md`, `frontend/tools/visual`
- 확인: master를 두 번 찍어 차이 0장, master와 비교해 차이 0장
- 관련: [트러블슈팅 015](../troubleshooting/015-visual-diff-frozen-clock.md)
- 남은 것: 없음
