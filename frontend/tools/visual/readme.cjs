// README용 화면 찍기 (운영 사이트, 시험 계정).
// 실제 휴대폰 크기(390×844) 뷰포트 그대로 찍는다. fullPage로 찍으면 고정된 아래 탭바가
// 처음 뷰포트 높이에 남아 그림 가운데에 끼어 보인다 (2026-11-29 README 그림에서 겪음).
//
// 사용: DEMO_EMAIL=... DEMO_PASSWORD=... node tools/visual/readme.cjs ../.visual/readme
// 계정은 환경변수로만 받는다. 파일에 남기지 않는다.
const path = require('path');
const { chromium } = require('playwright-core');
const B = process.env.BASE || 'https://yaksok.changhee.dev';
const OUT = process.argv[2] || '../.visual/readme';

(async () => {
  require('fs').mkdirSync(OUT, { recursive: true });
  const b = await chromium.launch({ channel: process.env.CHROME_CHANNEL || 'chrome' });
  // 로그인만 하는 맥락에서 쿠키를 받아 넘긴다
  const pre = await b.newContext();
  const r = await pre.request.post(B + '/api/v1/auth/login', { data: { email: process.env.DEMO_EMAIL, password: process.env.DEMO_PASSWORD } });
  if (!r.ok()) throw new Error('로그인 실패 ' + r.status());
  const state = await pre.storageState();
  await pre.close();

  const c = await b.newContext({ storageState: state, viewport: { width: 390, height: 844 }, deviceScaleFactor: 2, reducedMotion: 'reduce' });
  const p = await c.newPage();
  // 찍는 중에 복용 알림 창이 뜨면 닫는다
  await p.addLocatorHandler(p.getByRole('button', { name: '나중에' }), async (x) => { await x.click(); });
  for (const [n, u] of [['home', '/'], ['reminders', '/reminders'], ['supplements', '/my-supplements']]) {
    await p.goto(B + u);
    await p.waitForTimeout(2500);
    await p.screenshot({ path: path.join(OUT, n + '.png') });   // fullPage 쓰지 않음
  }
  await b.close();
})();
