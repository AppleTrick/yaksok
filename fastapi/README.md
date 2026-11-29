# 약속 AI 서버

사진에서 영양제 병·상자를 찾고 라벨 글자를 읽어 제품 이름 후보를 돌려주는 FastAPI 서버. 서버 두 개가 같은 폴더에 있다.

| | 새 서버 (외부 API 없음, **2026-11-29부터 운영**) | 옛 서버 (되돌릴 때를 위해 남김) |
|---|---|---|
| 진입점 | `app/main_onnx.py` | `app/main.py` |
| 경로 | `POST /ai/v1/analyze3` | `POST /ai/v1/analyze2` (권장), `/ai/v1/analyze` (PaddleOCR, 빈 값만 돌려줌) |
| 방식 | YOLO(ONNX) → RapidOCR(PP-OCRv5 한국어) → 이름 39,805개와 비교 | YOLO → Google Vision(물체 + OCR) → Gemini로 제품명 정제 |
| 이미지 | `onnx.Dockerfile` | `Dockerfile` |
| 의존성 | `requirements-onnx.txt` | `requirements.txt` |
| 상태 | 운영 (`/ai/v1/analyze3`, 성분표 `/ai/v1/ocr`) | 운영에서 내림 |

새 서버를 만든 이유와 결과: [AI 분석 리포트](../docs/report/AI_ONNX_REPORT.md), [부하 시험 리포트](../docs/report/LOAD_TEST_REPORT.md)

## 새 서버

### 모델 준비

모델 파일(`model/Version3.onnx`, 약 80MB)은 저장소에 없다. 저장소의 `model/Version3.pt`에서 만든다.

```bash
pip install ultralytics onnx
python tools/export_onnx.py        # model/Version3.onnx 생성
```

### 실행

```bash
pip install -r requirements-onnx.txt
uvicorn app.main_onnx:app --port 8000
# 또는
docker build -f onnx.Dockerfile -t yaksok-ai .   # OCR 모델을 빌드 때 이미지에 넣는다
```

| 경로 | 설명 |
|---|---|
| `POST /ai/v1/analyze3` | `multipart/form-data`의 `file` (JPEG, PNG, WEBP, 아이폰 MPO). 찾은 상자, 읽은 글자와 위치, 후보와 점수, 단계별 시간 |
| `POST /ai/v1/ocr` | 성분표(영양·기능정보) 사진 전체를 읽어 줄 단위로 돌려준다. 같은 높이의 글자 조각을 한 줄로 묶는다. 해석은 백엔드가 한다 ([DB에 없는 영양제](../docs/report/UNKNOWN_PRODUCT_REPORT.md)) |
| `GET /live` | 살아 있는지 |
| `GET /ready` | 모델을 예열했는지. 배포 healthcheck용 |

| 환경변수 | 기본 | 설명 |
|---|---|---|
| `ANALYZE_WORKERS` | 4 | 동시에 분석하는 수. 코어 수에 맞춘다 |
| `ANALYZE_QUEUE` | 8 | 기다릴 수 있는 수. 넘으면 503 |
| `ANALYZE_WAIT_SECONDS` | 8 | 이만큼 기다려도 차례가 안 오면 503 + `Retry-After` |
| `ORT_THREADS` | 2 | 분석 하나가 쓰는 연산 스레드 |
| `YOLO_ONNX_PATH` | `model/Version3.onnx` | 모델 위치 |

### 테스트

```bash
pytest tests
```

### 운영 배포 (2026-11-29 전환 완료)

부하 측정: [`tools/k6`](./tools/k6/README.md), 결과는 [부하 리포트 5·6절](../docs/report/LOAD_TEST_REPORT.md).

1. 빌드 서버에 `model/Version3.onnx`를 둔다. (운영 서버에는 2026-11-29에 올림, 해시 `87f6e1cf…`)
2. 운영 compose에서 `yaksok-fastapi`를 `onnx.Dockerfile`로 빌드하고 healthcheck를 `/ready`로 바꾼다.
3. 백엔드 `FASTAPI_URL`을 `http://<AI 서버>:8000/ai/v1/analyze3`으로 바꾼다.
4. 제품 DB는 2026-11-29에 채웠다 (제품 39,794개). AI 서버의 이름 목록 39,805개와 같은 CSV에서 왔다.

## 옛 서버

```bash
pip install -r requirements.txt
uvicorn app.main:app --port 8000
```

`fastapi/.env`에 `GOOGLE_APPLICATION_CREDENTIALS`(Vision 서비스 계정 키 경로)와 `GEMINI_API_KEY`(Google AI Studio 키)가 필요하다. `GET /test`에서 사진을 올려 볼 수 있다. `/ai/v1/analyze`(PaddleOCR)는 ARM 서버에서 세그폴트가 나서 OCR 없이 빈 값만 돌려준다 ([OCR 리포트](../docs/report/OCR_PIPELINE_TECHNICAL_REPORT.md)).

빌드에서 빼는 파일은 이미지마다 따로 둔다: 옛 이미지 `.dockerignore`(가상환경·새 모델 제외, `.env`와 Google 키는 이미지 안에서 읽으므로 둔다), 새 이미지 `onnx.Dockerfile.dockerignore`(키와 `.env`도 제외).
