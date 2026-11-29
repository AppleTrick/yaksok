# AI 서버 부하 측정 (k6)

[k6](https://k6.io)로 AI 서버에 사진을 보내 응답 시간·실패율·처리량을 재고, 같은 시간에 `docker stats`로 컨테이너 CPU·메모리를 1초마다 남긴다. 결과: [부하 시험 리포트 5절](../../../docs/report/LOAD_TEST_REPORT.md)

- k6는 설치하지 않고 공식 이미지 `grafana/k6`(arm64 있음)를 AI 서버와 같은 도커 망(`proxy`)에서 돌린다. Cloudflare·인터넷이 끼지 않아 서버만 잰다.
- 사진은 저장소에 없다. 서버의 `~/k6/photos/`에 둔다 (`analyze.js`의 `NAMES`).
- 기준(threshold): 실패율 1% 미만, 분석 시간 p95 10초 미만. 넘으면 k6가 실패로 끝난다.
- 503(바쁨)은 `busy_503`, 찾은 상자 수는 `found_boxes`로 따로 센다.

```bash
# 서버에서. ~/k6 에 analyze.js, run.sh, photos/
./run.sh a3-v2 yaksok-fastapi http://yaksok-fastapi:8000/ai/v1/analyze3 --vus 2 --iterations 16
./run.sh a3-v3 yaksok-fastapi http://yaksok-fastapi:8000/ai/v1/analyze3 --vus 3 --duration 60s
# 결과: ~/k6/out/<라벨>.txt (k6 요약), <라벨>.stats.csv (시각, 이름, CPU%, 메모리)
```

옛 경로(`analyze2`)는 사진마다 Google Vision·Gemini를 유료로 부른다. 잴 때는 `--iterations`로 장수를 정한다.
