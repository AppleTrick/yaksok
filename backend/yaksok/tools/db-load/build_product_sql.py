"""식약처 건강기능식품 CSV로 제품·성분 적재 SQL을 만든다 (DB 재구축 계획 1단계).

사용:
    git show 564881a:backend/yaksok/src/main/resources/data/parsed_ingredients.json > /tmp/parsed_ingredients.json
    python build_product_sql.py /tmp/parsed_ingredients.json out/

만드는 파일:
    out/load.sql      적재 (기존 행은 건드리지 않고 없는 것만 넣는다. 여러 번 돌려도 같은 결과)
    out/rollback.sql  되돌리기 (load.sql이 넣은 행만 지운다. 적재 전 최대 id를 기준으로)
    out/report.md     적재율과 버린 이유별 개수

원칙 (docs/plan/DB_REBUILD_PLAN.md):
- 성분 이름은 공백·기호만 맞춰 사전(ingredient.csv)과 잇는다. 사전에 없는 이름(잔류 용매, 품질 검사 항목 등)은 버린다.
- 요청 중에 LLM이 성분을 만들지 않는다. 여기서 못 넣은 성분은 비워 둔다.
- 제품 구분은 아직 이름으로 한다 (CSV에 품목제조번호가 없다). 같은 이름은 처음 나온 행을 쓴다.
"""
import csv
import json
import os
import re
import sys
from collections import Counter

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'data')
csv.field_size_limit(10 ** 9)

# 품질 검사 항목: 성분이 아니다
NOISE = re.compile(r'성상|대장균|세균|붕해|붕괴|이물|산가|과산화물|수분|중금속|납|카드뮴|수은|비소|아플라톡신|벤조피렌|잔류|맛|냄새')
NUM = re.compile(r'^\d+(\.\d+)?$')
# 사전과 글자가 다른 같은 성분 (버린 이름 순위표를 보고 하나씩 늘린다)
SYNONYMS = {'셀렌': '셀레늄'}


def norm(s):
    """공백·기호를 지워 이름을 맞춘다. 예: '비타민C' == '비타민 C', '셀렌'은 사전에 동의어가 없으면 안 맞는다."""
    return re.sub(r'[\s·ㆍ,()\[\].\-_/]', '', s or '').lower()


def q(s):
    """SQL 문자열 (MySQL)."""
    if s is None:
        return 'NULL'
    return "'" + str(s).replace('\\', '\\\\').replace("'", "''") + "'"


def num(x):
    return x if x is not None else 'NULL'


def main(parsed_path, out_dir):
    os.makedirs(out_dir, exist_ok=True)
    report = Counter()

    # 1) 성분 사전
    ingredients = {}  # 정식 이름 -> (min, max, unit)
    for r in csv.DictReader(open(os.path.join(RES, 'ingredient.csv'), encoding='utf-8-sig')):
        name = (r.get('ingredient_name') or '').strip()
        if not name or name in ingredients:
            continue
        f = lambda v: float(v) if re.fullmatch(r'[\d.]+', (v or '').strip()) else None
        ingredients[name] = (f(r.get('min_intake_value')), f(r.get('max_intake_value')), (r.get('display_unit') or '').strip() or None)
    by_norm = {}
    for name in ingredients:
        by_norm.setdefault(norm(name), name)  # 공백만 다른 두 이름이면 먼저 나온 것을 쓴다

    # 2) 제품 (이름 기준, 처음 나온 행)
    products = {}
    rows = 0
    for r in csv.DictReader(open(os.path.join(RES, 'health_food_translated.csv'), encoding='utf-8-sig')):
        rows += 1
        name = (r['PRDLST_NM'] or '').strip()
        if not name:
            report['제품: 이름 없음'] += 1
            continue
        if name in products:
            report['제품: 이름이 겹쳐 뒤 행을 버림'] += 1
            continue
        products[name] = (r.get('PRIMARY_FNCLTY'), r.get('NTK_MTHD'), r.get('IFTKN_ATNT_MATR_CN'))

    # 3) 제품별 성분
    pairs = {}  # (제품명, 성분명) -> (함량, 단위)
    product_has = set()
    missing = Counter()
    for p in json.load(open(parsed_path, encoding='utf-8')):
        pname = (p.get('product_name') or '').strip()
        if pname not in products:
            continue
        for it in p.get('parsed_ingredients') or []:
            report['성분 항목: 전체'] += 1
            raw = (it.get('name') or '').strip()
            if NOISE.search(raw):
                report['성분 항목: 품질 검사 항목이라 버림'] += 1
                continue
            v = str(it.get('value') or '').replace(',', '').strip()
            unit = (it.get('value_unit') or it.get('name_unit') or '').strip()
            if not NUM.match(v) or not unit:
                report['성분 항목: 함량이 숫자+단위가 아니라 버림'] += 1
                continue
            canon = by_norm.get(norm(SYNONYMS.get(raw, raw)))
            if not canon:
                report['성분 항목: 사전에 없는 이름이라 버림'] += 1
                missing[raw] += 1
                continue
            amount = float(v)
            if amount < 0.005:
                # 함량 칸이 DECIMAL(38,2)라 0이 된다. 0으로 넣으면 "안 들어 있음"처럼 보인다
                report['성분 항목: 0.005 미만이라 칸에 담기지 않아 버림'] += 1
                continue
            key = (pname, canon)
            if key in pairs:
                report['성분 항목: 같은 제품에 같은 성분이 또 나와 버림'] += 1
                continue
            pairs[key] = (amount, unit[:255])
            product_has.add(pname)
            if raw in SYNONYMS:
                report['성분 항목: 적재 (동의어)'] += 1
            elif raw == canon:
                report['성분 항목: 적재 (이름이 사전과 같음)'] += 1
            else:
                report['성분 항목: 적재 (공백·기호만 맞춤)'] += 1

    # 4) SQL
    with open(os.path.join(out_dir, 'load.sql'), 'w', encoding='utf-8') as f:
        w = f.write
        w('-- build_product_sql.py가 만든 파일. 손으로 고치지 않는다\n')
        w('SET NAMES utf8mb4;\n')
        w('-- 되돌리기 기준 (적재 전 최대 id)\n')
        w('CREATE TABLE IF NOT EXISTS load_marker (name VARCHAR(64) PRIMARY KEY, product_max BIGINT, ingredient_max BIGINT, pi_max BIGINT, created_at DATETIME DEFAULT CURRENT_TIMESTAMP);\n')
        w("INSERT IGNORE INTO load_marker(name, product_max, ingredient_max, pi_max) SELECT 'product-load-v1', COALESCE((SELECT MAX(id) FROM product),0), COALESCE((SELECT MAX(id) FROM ingredient),0), COALESCE((SELECT MAX(id) FROM product_ingredient),0);\n")
        w('-- 제품 이름으로 찾는 일이 많다 (분석 결과 → DB 제품). 4만 개를 매번 훑지 않게\n')
        w("SET @idx := (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'product' AND index_name = 'idx_product_name');\n")
        w("SET @sql := IF(@idx = 0, 'CREATE INDEX idx_product_name ON product (PRDLST_NM)', 'SELECT 1');\nPREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;\n\n")

        w('-- 1) 성분 사전: 이름이 이미 있으면 건너뛴다 (ingredient_name UNIQUE)\n')
        vals = [f'({q(n)},{num(a)},{num(b)},{q(u)})' for n, (a, b, u) in ingredients.items()]
        for i in range(0, len(vals), 500):
            w('INSERT IGNORE INTO ingredient (ingredient_name, min_intake_value, max_intake_value, display_unit) VALUES\n' + ',\n'.join(vals[i:i + 500]) + ';\n')

        w('\n-- 2) 제품: 이름이 이미 있으면 건너뛴다\n')
        w('CREATE TEMPORARY TABLE load_product (PRDLST_NM VARCHAR(255) PRIMARY KEY, PRIMARY_FNCLTY TEXT, NTK_MTHD TEXT, IFTKN_ATNT_MATR_CN TEXT);\n')
        vals = [f'({q(n)},{q(a)},{q(b)},{q(c)})' for n, (a, b, c) in products.items()]
        for i in range(0, len(vals), 300):
            # 표의 정렬 규칙(utf8mb4_unicode_ci)은 대소문자만 다른 이름을 같게 본다. 겹치면 앞의 것만 남긴다
            w('INSERT IGNORE INTO load_product VALUES\n' + ',\n'.join(vals[i:i + 300]) + ';\n')
        w('INSERT INTO product (PRDLST_NM, PRIMARY_FNCLTY, NTK_MTHD, IFTKN_ATNT_MATR_CN)\n'
          'SELECT l.PRDLST_NM, l.PRIMARY_FNCLTY, l.NTK_MTHD, l.IFTKN_ATNT_MATR_CN FROM load_product l\n'
          'WHERE NOT EXISTS (SELECT 1 FROM product p WHERE p.PRDLST_NM = l.PRDLST_NM);\n')

        w('\n-- 3) 제품별 성분: 이미 있는 (제품, 성분) 쌍은 건너뛴다 (uk_product_ingredient)\n')
        w('CREATE TEMPORARY TABLE load_pi (PRDLST_NM VARCHAR(255), ingredient_name VARCHAR(255), amount DECIMAL(38,2), unit VARCHAR(255));\n')
        vals = [f'({q(p)},{q(i)},{a},{q(u)})' for (p, i), (a, u) in pairs.items()]
        for i in range(0, len(vals), 1000):
            w('INSERT INTO load_pi VALUES\n' + ',\n'.join(vals[i:i + 1000]) + ';\n')
        w('INSERT IGNORE INTO product_ingredient (product_id, ingredient_id, ingredient_amount, amount_unit)\n'
          'SELECT (SELECT MIN(p.id) FROM product p WHERE p.PRDLST_NM = l.PRDLST_NM), i.id, l.amount, l.unit\n'
          'FROM load_pi l JOIN ingredient i ON i.ingredient_name = l.ingredient_name;\n')
        w('\nDROP TEMPORARY TABLE load_product;\nDROP TEMPORARY TABLE load_pi;\n')

    with open(os.path.join(out_dir, 'rollback.sql'), 'w', encoding='utf-8') as f:
        f.write('-- load.sql이 넣은 행만 지운다. 적재 뒤 사용자가 그 제품을 등록했다면 user_product가 막는다 (외래 키)\n'
                'SET NAMES utf8mb4;\n'
                "SELECT product_max, ingredient_max, pi_max INTO @p, @i, @pi FROM load_marker WHERE name = 'product-load-v1';\n"
                'DELETE FROM product_ingredient WHERE id > @pi;\n'
                'DELETE FROM product WHERE id > @p;\n'
                'DELETE FROM ingredient WHERE id > @i AND id NOT IN (SELECT ingredient_id FROM product_ingredient);\n'
                "DELETE FROM load_marker WHERE name = 'product-load-v1';\n")

    loaded = sum(v for k, v in report.items() if k.startswith('성분 항목: 적재'))
    candidates = loaded + report['성분 항목: 사전에 없는 이름이라 버림'] + report['성분 항목: 0.005 미만이라 칸에 담기지 않아 버림']
    lines = ['# 제품·성분 적재 리포트 (build_product_sql.py)', '',
             f'- CSV 행 {rows:,}, 제품(고유 이름) **{len(products):,}**',
             f'- 성분 사전 {len(ingredients):,}개',
             f'- 제품별 성분 **{len(pairs):,}행**, 성분이 하나라도 들어간 제품 **{len(product_has):,}개** ({len(product_has) / len(products):.1%})',
             f'- 숫자+단위 함량 중 적재율 **{loaded / candidates:.1%}** ({loaded:,} / {candidates:,})', '',
             '| 항목 | 개수 |', '|---|---|'] + [f'| {k} | {v:,} |' for k, v in sorted(report.items())] + [
             '', '## 사전에 없어 버린 이름 상위 30', '', '| 이름 | 개수 |', '|---|---|'] + [f'| {k} | {v:,} |' for k, v in missing.most_common(30)]
    open(os.path.join(out_dir, 'report.md'), 'w', encoding='utf-8').write('\n'.join(lines) + '\n')
    print('\n'.join(lines[:7]))


if __name__ == '__main__':
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    main(sys.argv[1], sys.argv[2])
