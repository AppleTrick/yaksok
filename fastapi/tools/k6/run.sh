#!/bin/bash
# 사용: run.sh <라벨> <대상 컨테이너> <URL> <k6 인자...>
set -e
L=$1; C=$2; U=$3; shift 3
D=~/k6/out; mkdir -p $D
( while true; do docker stats --no-stream --format "{{.Name}},{{.CPUPerc}},{{.MemUsage}}" $C | sed "s/^/$(date +%s),/"; sleep 1; done ) > $D/$L.stats.csv &
S=$!
docker run --rm --user "$(id -u):$(id -g)" --network proxy -v ~/k6:/scripts:ro -v ~/k6/photos:/photos:ro -v $D:/out -e URL=$U \
  grafana/k6:latest run --quiet --summary-export /out/$L.summary.json "$@" /scripts/analyze.js > $D/$L.txt 2>&1 || true
kill $S
tail -40 $D/$L.txt
