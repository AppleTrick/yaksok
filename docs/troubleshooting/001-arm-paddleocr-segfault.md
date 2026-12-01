# 001. PaddleOCR을 배포했다면 서버가 통째로 죽었을 것 — ARM 세그폴트

| 항목 | 내용 |
|---|---|
| 날짜 | 2026-06 |
| 분야 | AI 서버 |
| 관련 | 없음 |

[목록으로](./README.md)

## 증상

OCR 서버를 새 환경에 재설치하니 PP-OCRv5 모델 로드 자체가 실패: `(InvalidArgument) Type of attribute: strides is not right`.

## 추적

`requirements.txt`를 보니 버전 고정이 비대칭이었다: `paddlepaddle==3.0.0`(정확히 고정) vs `paddleocr>=2.9.0`(하한만). 처음엔 최신이던 paddleocr가 시간이 지나 3.7.0으로 드리프트됐고, 이 버전이 받는 모델이 더 새로운 PIR 포맷이라 고정된 런타임이 해석하지 못했다.

## 더 깊은 추적

호환 조합(`paddleocr==3.1.1` + `paddlex==3.1.1` + `paddlepaddle==3.0.0`)을 역추적해 모델 *로드*는 성공시켰다. 그런데 실제 `predict()` 호출 시 **다른 지점에서 세그폴트가 발생하며 uvicorn 프로세스 전체가 죽었다.** 운영 호스트가 `docker ps`로 확인 결과 **linux/arm64**였고, PaddlePaddle ARM 추론 빌드의 PIR 경로 불안정이 원인으로 보였다.

## 해결

버전 핀을 적용하지 않고 원복. 레거시 OCR 경로(`/ai/v1/analyze`)는 OCR 실패 시 빈 값만 반환하는 안전 상태로 유지하고, 운영은 Google Vision 경로(`/analyze2`)로. 세그폴트가 같은 프로세스의 Vision 경로까지 끌고 죽는 것을 막기 위한 선택.

## 교훈

`>=` 하한 핀은 시간이 지나면 반드시 깨진다. 그리고 "고쳤다"고 생각한 버전 조합이 로드는 통과하고 추론에서 죽을 수 있다 — **끝까지 실행해봐야 안다.** 배포 전에 이걸 발견한 것이 사고를 막았다.
