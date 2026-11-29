// 약속 AI 서버 부하 측정 (k6). 사진 8장을 돌려 가며 보낸다.
// 실행: k6 run -e URL=http://yaksok-fastapi:8000/ai/v1/analyze2 analyze.js
import http from 'k6/http';
import { check } from 'k6';
import { Trend, Counter } from 'k6/metrics';

const NAMES = ['40_0.jpg','40_1.jpg','51_0.jpg','51_1.jpg','77_0.jpg','77_1.jpg','centrum-gummy.webp','sample-original.jpg'];
const PHOTOS = NAMES.map(n => ({ name: n, data: open('/photos/' + n, 'b') }));
const analyzeTime = new Trend('analyze_time', true);
const busy = new Counter('busy_503');
const found = new Counter('found_boxes');

export const options = {
  discardResponseBodies: false,
  thresholds: {
    http_req_failed: ['rate<0.01'],
    analyze_time: ['p(95)<10000'],
  },
  summaryTrendStats: ['min', 'med', 'avg', 'p(90)', 'p(95)', 'max'],
};

export default function () {
  const p = PHOTOS[(__VU * 7 + __ITER) % PHOTOS.length];
  const type = p.name.endsWith('.webp') ? 'image/webp' : 'image/jpeg';
  const res = http.post(__ENV.URL, { file: http.file(p.data, p.name, type) }, { timeout: '60s', tags: { photo: p.name } });
  if (res.status === 503) busy.add(1);
  if (res.status === 200) {
    analyzeTime.add(res.timings.duration);
    try {
      const b = res.json();
      const n = (b.analysis_results || b.results || b.boxes || []).length;
      found.add(n);
    } catch (e) {}
  }
  check(res, { 'status 200': r => r.status === 200 });
}
