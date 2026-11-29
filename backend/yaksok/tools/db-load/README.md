# 제품·성분 적재

식약처 건강기능식품 CSV(`src/main/resources/data/`)로 운영 DB의 `product`, `ingredient`, `product_ingredient`를 채우는 SQL을 만든다. [DB 재구축 계획](../../../../docs/plan/DB_REBUILD_PLAN.md)의 1단계다.

예전 적재 코드(`global/init/*DataLoader`)는 통째로 주석 처리돼 있었고, 성분 이름이 사전과 글자까지 같아야 들어가 적재율이 52%였다. 그래서 운영 DB에는 제품이 1개뿐이었다.

## 만들기

```bash
git show 564881a:backend/yaksok/src/main/resources/data/parsed_ingredients.json > /tmp/parsed_ingredients.json   # 기준 규격을 성분별로 쪼갠 파일 (78MB, 저장소에서 뺐던 것)
python build_product_sql.py /tmp/parsed_ingredients.json out/
```

`out/load.sql`(약 40MB), `out/rollback.sql`, `out/report.md`가 생긴다. SQL은 저장소에 넣지 않는다.

## 적용 (운영)

```bash
docker exec -i -e MYSQL_PWD=… mysql-db mysql --default-character-set=utf8mb4 -u… <DB> < out/load.sql
```

- 기존 행은 건드리지 않는다. 이름이 이미 있는 제품·성분과 이미 있는 (제품, 성분) 쌍은 건너뛴다. 여러 번 돌려도 같은 결과다.
- 제품 이름 인덱스 `idx_product_name`을 만든다 (없을 때만). 분석 결과의 이름으로 제품을 찾는다.
- 되돌리기 기준(적재 전 최대 id)을 `load_marker` 표에 남긴다. `out/rollback.sql`은 그 뒤로 들어간 행만 지운다.

## 규칙

- 성분 이름은 공백·기호만 맞춰 사전(`ingredient.csv`, 365개)과 잇는다. 동의어는 `SYNONYMS`에 하나씩 넣는다 (지금 `셀렌 → 셀레늄`).
- 성상·대장균·중금속 같은 품질 검사 항목, 사전에 없는 이름(잔류 용매 등), 숫자+단위가 아닌 함량은 버린다.
- 함량 칸이 `DECIMAL(38,2)`라 0.005 미만은 0이 된다. 0으로 넣지 않고 버린다.
- 제품은 아직 이름으로 구분한다 (CSV에 품목제조번호가 없다). 같은 이름은 처음 나온 행.

## 결과 (2026-11-29)

[REPORT.md](./REPORT.md). 운영과 같은 구조의 로컬 MySQL에서 시험: 적재 7초, 제품 39,794 / 성분 365 / 제품별 성분 124,089, 다시 돌려도 그대로, 되돌리기 정확.
