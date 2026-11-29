// docs/FEATURES.md 아래쪽 "파일별 목록"을 코드 주석에서 만든다.
//   node tools/features/build.mjs          다시 만든다
//   node tools/features/build.mjs --check  코드 주석과 문서가 어긋나면 실패 (고칠 것: 위 명령)
//
// 읽는 것
//   파일 머리: 기능·하는 일·연결·주의 줄 (Java·TS는 /** */ 안, 파이썬은 모듈 docstring 안)
//   한 줄 설명: Java·TS는 선언 바로 위의 /** 한 줄 */, 파이썬은 def 바로 아래 """한 줄"""
// FEATURES.md에서 표시 줄 사이만 바꾼다. 그 위는 사람이 쓴다.
import fs from 'node:fs';
import path from 'node:path';

const ROOT = path.resolve(path.dirname(new URL(import.meta.url).pathname.replace(/^\/(\w:)/, '$1')), '../..');
const DOC = path.join(ROOT, 'docs/FEATURES.md');
const START = '<!-- 파일별 목록: 자동 생성 시작 (node tools/features/build.mjs) -->';
const END = '<!-- 파일별 목록: 자동 생성 끝 -->';
const AREAS = [
  { name: '백엔드', dir: 'backend/yaksok/src', ext: /\.java$/ },
  { name: '프론트엔드', dir: 'frontend/src', ext: /\.tsx?$/ },
  { name: '프론트엔드', dir: 'frontend/tools', ext: /\.py$/ },
  { name: 'AI 서버', dir: 'fastapi', ext: /\.py$/ },
];
const KEYS = ['기능', '하는 일', '연결', '주의'];
const HTTP = { GetMapping: 'GET', PostMapping: 'POST', PutMapping: 'PUT', DeleteMapping: 'DELETE', PatchMapping: 'PATCH' };

function walk(dir, ext, out = []) {
  if (!fs.existsSync(dir)) return out;
  for (const f of fs.readdirSync(dir).sort()) {
    if (['node_modules', '.next', '__pycache__', '.venv', 'SaveImage'].includes(f)) continue;
    const p = path.join(dir, f);
    if (fs.statSync(p).isDirectory()) walk(p, ext, out);
    else if (ext.test(f)) out.push(p);
  }
  return out;
}

// 머리 줄: " * 기능: ..." 또는 파이썬 docstring 안의 "기능: ..."
function header(lines) {
  const h = {};
  for (const l of lines.slice(0, 80)) {
    const m = l.match(/^\s*\*?\s*(기능|하는 일|연결|주의):\s*(.+?)\s*$/);
    if (m && !h[m[1]]) h[m[1]] = m[2];
    if (h['기능'] && /^\s*(\*\/|""")/.test(l)) break;
  }
  return h['기능'] ? h : null;
}

const pathOf = (s) => (s.match(/(?:value\s*=\s*)?"([^"]*)"/) || [, ''])[1];

function javaItems(lines) {
  const items = [];
  let prefix = '';
  for (let i = 0; i < lines.length; i++) {
    const rm = lines[i].match(/^@RequestMapping\((.*)\)/);
    if (rm) prefix = pathOf(rm[1]);
    const d = lines[i].match(/^\s*\/\*\*\s*(.+?)\s*\*\/\s*$/);
    if (!d) continue;
    let j = i + 1, api = '', sched = false;
    for (; j < lines.length && /^\s*@/.test(lines[j]); j++) {
      const a = lines[j].match(/^\s*@(\w+)(?:\((.*))?/);
      if (HTTP[a[1]]) api = `${HTTP[a[1]]} ${prefix}${pathOf(a[2] || '')}`;
      if (a[1] === 'Scheduled') sched = true;
    }
    const decl = lines[j] || '';
    const c = decl.match(/\b(class|interface|enum|record)\s+(\w+)/);
    const m = decl.match(/(\w+)\s*\(/);
    const name = c ? c[2] : m && !/^\s*(return|if|for|while|new)\b/.test(decl) ? m[1] + '()' : null;
    if (name) items.push({ name, text: d[1], api, sched });
  }
  return items;
}

const TS_DECL = /^\s*(?:export\s+(?:default\s+)?)?(?:async\s+)?(?:function\s+(\w+)|(?:const|let)\s+(\w+)\s*(?::[^=]+)?=)/;
function tsItems(lines) {
  const items = [];
  for (let i = 0; i < lines.length - 1; i++) {
    const d = lines[i].match(/^\s*\/\*\*\s*(.+?)\s*\*\/\s*$/);
    const m = d && lines[i + 1].match(TS_DECL);
    if (m) items.push({ name: m[1] || m[2], text: d[1] });
  }
  return items;
}

function pyItems(lines) {
  const items = [];
  for (let i = 0; i < lines.length - 1; i++) {
    const m = lines[i].match(/^(\s*)(?:async\s+)?(def|class)\s+(\w+)/);
    if (!m) continue;
    let j = i;
    while (j < lines.length && !/:\s*(#.*)?$/.test(lines[j])) j++; // 여러 줄 def
    const d = (lines[j + 1] || '').match(/^\s*(?:r|f)?"""\s*(.+?)\s*(?:""")?\s*$/);
    const route = (lines[i - 1] || '').match(/^@(?:app|router)\.(get|post|put|delete)\("([^"]+)"/);
    if (d && d[1] !== '"""') items.push({ name: m[3] + (m[2] === 'def' ? '()' : ''), text: d[1], api: route ? `${route[1].toUpperCase()} ${route[2]}` : '' });
  }
  return items;
}

function collect() {
  const files = [];
  for (const a of AREAS) {
    for (const f of walk(path.join(ROOT, a.dir), a.ext)) {
      const lines = fs.readFileSync(f, 'utf8').replace(/\r/g, '').split('\n');
      const h = header(lines);
      const rel = path.relative(ROOT, f).split(path.sep).join('/');
      const items = f.endsWith('.java') ? javaItems(lines) : f.endsWith('.py') ? pyItems(lines) : tsItems(lines);
      files.push({ area: a.name, rel, h, items, test: /\/test\/|tests\//.test(rel) });
    }
  }
  return files;
}

const short = (rel) => rel.replace('backend/yaksok/src/main/java/com/ssafy/yaksok/', 'back/').replace('backend/yaksok/src/test/java/com/ssafy/yaksok/', 'back-test/').replace('frontend/src/', 'front/').replace('fastapi/', 'ai/');
const cell = (s) => (s || '').replace(/\|/g, '\\|');

// 영역마다 조금씩 다른 기능 이름을 한 묶음으로. 첫 기능 이름의 앞이 같으면 그 묶음이다
const GROUPS = [
  ['사진 분석', ['사진 분석']],
  ['DB에 없는 제품 찾기', ['DB에 없는 제품 찾기']],
  ['성분표로 직접 등록', ['개인 등록', '성분표 등록']],
  ['과다 섭취 판단', ['과다 섭취 판단']],
  ['영양제 리포트', ['영양제 리포트']],
  ['내 영양제', ['내 영양제']],
  ['홈', ['홈']],
  ['복용 알림', ['복용 알림']],
  ['복용 기록', ['복용 기록']],
  ['로그인·가입', ['로그인', '인증', '회원가입', '비밀번호 찾기']],
  ['내 정보', ['계정', '내 정보']],
  ['질환', ['질환']],
  ['공통', ['공통', '화면 공통', '화면 비교']],
  ['안 쓰는 코드', ['(안 쓰임)']],
];
function groupOf(label) {
  const first = label.split(/,\s*/)[0];
  const hit = GROUPS.find(([, keys]) => keys.some((k) => first.startsWith(k)));
  return hit ? hit[0] : first;
}
// GitHub 제목 링크 모양 (글자·숫자·붙임표만, 빈칸은 붙임표)
const anchor = (t) => t.toLowerCase().replace(/[^\p{L}\p{N}\s-]/gu, '').replace(/\s/g, '-');

function render(files) {
  const groups = new Map(GROUPS.map(([g]) => [g, []]));
  for (const f of files.filter((x) => x.h)) {
    const g = groupOf(f.h['기능']);
    if (!groups.has(g)) groups.set(g, []);
    groups.get(g).push(f);
  }
  for (const [g, list] of groups) if (!list.length) groups.delete(g);
  const none = files.filter((x) => !x.h);
  const out = [START, '', `코드 주석에서 만든 목록이다. 파일 ${files.length}개 중 머리 설명이 있는 파일 ${files.length - none.length}개, 한 줄 설명 ${files.reduce((n, f) => n + f.items.length, 0)}개.`, ''];
  out.push('경로 줄임: `back/` = backend/yaksok/src/main/java/com/ssafy/yaksok/, `back-test/` = 같은 곳의 test, `front/` = frontend/src/, `ai/` = fastapi/', '');
  out.push('| 기능 | 파일 수 |', '|---|---|');
  for (const [g, l] of groups) out.push(`| [${g}](#${anchor(`${g} (${l.length})`)}) | ${l.length} |`);
  out.push('');
  for (const g of groups.keys()) {
    const list = groups.get(g).sort((a, b) => a.area.localeCompare(b.area, 'ko') || a.rel.localeCompare(b.rel));
    out.push(`### ${g} (${list.length})`, '');
    for (const f of list) {
      const label = f.h['기능'];
      out.push(`#### \`${short(f.rel)}\`${label !== g ? ` · ${label}` : ''}${f.test && !label.includes('시험') ? ' · 시험' : ''}`, '');
      out.push(`${f.h['하는 일'] || ''}`, '');
      if (f.h['연결']) out.push(`- 연결: ${f.h['연결']}`);
      if (f.h['주의']) out.push(`- 주의: ${f.h['주의']}`);
      if (f.h['연결'] || f.h['주의']) out.push('');
      if (f.items.length) {
        out.push('| 이름 | 하는 일 |', '|---|---|');
        for (const it of f.items) {
          const tag = [it.api && `\`${it.api}\``, it.sched && '스케줄러'].filter(Boolean).join(' ');
          out.push(`| \`${it.name}\` | ${cell(it.text)}${tag ? ` (${tag})` : ''} |`);
        }
        out.push('');
      }
    }
  }
  const made = none.filter((f) => /themes\/|astryx-themes/.test(f.rel));
  const rest = none.filter((f) => !made.includes(f));
  if (rest.length) {
    out.push('### 머리 설명이 없는 파일', '', '통째로 주석 처리된 파일이다. 지울지 정해야 한다 (위 "알려진 문제").', '');
    for (const f of rest) out.push(`- \`${short(f.rel)}\``);
    out.push('');
  }
  if (made.length) {
    out.push('### 도구가 만드는 파일', '', 'Astryx 테마 도구(`npx astryx theme`)가 만든다. 손으로 고치지 않는다.', '');
    for (const f of made) out.push(`- \`${short(f.rel)}\``);
    out.push('');
  }
  out.push(END);
  return out.join('\n');
}

const generated = render(collect());
const doc = fs.existsSync(DOC) ? fs.readFileSync(DOC, 'utf8').replace(/\r/g, '') : `# 기능 지도\n\n${START}\n${END}\n`;
const a = doc.indexOf(START), b = doc.indexOf(END);
if (a < 0 || b < 0) { console.error('FEATURES.md에서 자동 생성 표시 줄을 찾지 못했습니다'); process.exit(2); }
const next = doc.slice(0, a) + generated + doc.slice(b + END.length);
if (process.argv.includes('--check')) {
  if (next !== doc) { console.error('docs/FEATURES.md가 코드 주석과 다릅니다. node tools/features/build.mjs 로 다시 만드세요'); process.exit(1); }
  console.log('FEATURES.md 최신');
} else {
  fs.writeFileSync(DOC, next);
  console.log('FEATURES.md 다시 만듦');
}
