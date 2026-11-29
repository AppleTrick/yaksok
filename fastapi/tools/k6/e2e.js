// 약속 앱 전체 경로 측정: 로그인 → POST /api/v1/analyze (백엔드 → AI 서버 → DB 후보 조회)
// 계정은 환경변수 ACCOUNTS="메일1:비번1,메일2:비번2" 로만 받는다 (파일에 남기지 않음)
import http from 'k6/http';
import { check } from 'k6';
import { Trend, Counter } from 'k6/metrics';

const NAMES = ['40_0.jpg','51_0.jpg','77_0.jpg','77_1.jpg','centrum-gummy.webp','sample-original.jpg','40_1.jpg','51_1.jpg'];
const PHOTOS = NAMES.map(n => ({ name: n, data: open('/photos/' + n, 'b') }));
const ACC = (__ENV.ACCOUNTS || '').split(',').map(s => s.split(':'));
const B = __ENV.BASE || 'http://yaksok-back:8080';
const analyzeTime = new Trend('analyze_time', true);
const limited = new Counter('limited_429');
const busy = new Counter('busy_503');
const withProduct = new Counter('db_product_found');

export const options = {
  thresholds: { http_req_failed: ['rate<0.01'], analyze_time: ['p(95)<10000'] },
  summaryTrendStats: ['min', 'med', 'avg', 'p(90)', 'p(95)', 'max'],
};

let COOKIE = '';

export default function () {
  if (__ITER === 0) {
    const [email, password] = ACC[(__VU - 1) % ACC.length];
    const r = http.post(B + '/api/v1/auth/login', JSON.stringify({ email, password }), { headers: { 'Content-Type': 'application/json' }, tags: { name: 'login' } });
    check(r, { 'login 200': x => x.status === 200 });
    // 쿠키에 Secure가 붙어 있어 내부 http에서는 k6가 다시 보내지 않는다. 받은 값을 직접 붙인다
    COOKIE = Object.entries(r.cookies).map(([k, v]) => k + '=' + v[0].value).join('; ');
  }
  const p = PHOTOS[(__VU * 3 + __ITER) % PHOTOS.length];
  const type = p.name.endsWith('.webp') ? 'image/webp' : 'image/jpeg';
  const res = http.post(B + '/api/v1/analyze', { file: http.file(p.data, p.name, type) }, { timeout: '60s', tags: { name: 'analyze' }, headers: { Cookie: COOKIE }, jar: new http.CookieJar() });
  if (res.status === 429) limited.add(1);
  if (res.status === 503) busy.add(1);
  if (res.status === 200) {
    analyzeTime.add(res.timings.duration);
    try {
      const prods = res.json().data.reportData.products || [];
      for (const x of prods) if ((x.candidates || []).some(c => c.productId)) withProduct.add(1);
    } catch (e) {}
  }
  check(res, { 'analyze 200': r => r.status === 200 });
}
