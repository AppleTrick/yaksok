# 약속 프론트엔드

Next.js PWA. 화면은 [Astryx](https://github.com/meta/astryx) 디자인 시스템 위에 약속 테마(방향 A: 따뜻한 루틴 + AI 신호)로 짰다.

**화면을 만들거나 고치기 전에 [DESIGN.md](./DESIGN.md)와 [AGENTS.md](./AGENTS.md)(Astryx 안내)를 읽는다.** 디자인을 바꾼 과정은 [디자인 리포트](../docs/report/DESIGN_REPORT.md)에 있다.

## 화면

| 경로 | 화면 |
|---|---|
| `/` | 홈: 지금 먹을 차례, 오늘 일정 |
| `/camera` → `/report` | 찍기 → 분석 결과(찾은 상자, 단계별 시간, 후보 고르기) → 리포트(결론, 성분별 하루 상한) → 등록 |
| `/my-supplements` | 내 영양제 (약장 카드, 직접 추가) |
| `/reminders` | 알림 (다음 알림, 하루 일정, 방해금지) |
| `/settings` | 나 (정보, 질환, 어두운 화면, 로그아웃) |
| `/login` `/signup` `/find-password` | 로그인·가입 |

## 기술

Next.js 16 (App Router) · React 19 · TypeScript · Astryx(`@astryxdesign/core`, 베타라 버전 고정) · Pretendard · Framer Motion · PWA(`@ducanh2912/next-pwa`) · Firebase FCM + SSE · Axios

## 구조

```
src/
├── app/                  화면 (App Router), AstryxRoot(테마·한국어·밝은/어두운 모드)
├── features/             화면별 기능 (home, scan, report, alarms, my-supplements, mypage, login, notification …)
├── components/           여러 화면이 쓰는 부품 (SubPageHeader, 복용 알림 창)
├── layout/               탭바
├── services/             API, 사용자 정보 공유(useUserInfo)
├── styles/tokens.css     화면 틀 토큰과 예전 이름 연결
└── themes/yaksok/        Astryx 테마 (앱이 읽는 복사본. 편집기만 쓴다, 손대지 않는다)
themes/yaksok/            Astryx 테마 원본 (편집기로 고친다)
tools/visual/             화면 비교, 7가지 크기 검사
tools/astryx-check.cjs    테마 원본과 복사본이 같은지
public/firebase-messaging-sw.js   푸시 받기, 묶음 알림의 "먹었어요"
```

## 실행

```bash
npm ci
npm run dev            # http://localhost:3000, /api는 백엔드(localhost:8080)로
```

푸시(Firebase)와 카카오 로그인은 구현돼 있고 지금 운영에서는 꺼 두었다. 빌드 인자가 비어 있으면 카카오 버튼은 숨고, 알림 화면에 "앱을 닫으면 알림이 오지 않아요"를 보여 준다.

## 점검

```bash
npx tsc --noEmit && npm run build
npx astryx doctor --built .          # fail이 없어야 한다
npm run astryx:check                 # 테마를 고쳤다면
npx next start -p 3000 &             # 아래 두 개는 서버를 띄운 뒤
node tools/visual/capture.cjs ../.visual/after && python tools/visual/diff.py ../.visual/before ../.visual/after
node tools/visual/responsive.cjs ../.visual/resp
```

Astryx CLI(`@astryxdesign/cli`)는 Node 22.13 이상이 필요하다. 빌드에는 쓰이지 않아 배포 이미지(Node 20)에는 영향이 없다.
