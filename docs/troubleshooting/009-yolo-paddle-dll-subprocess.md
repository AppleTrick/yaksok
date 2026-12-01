# 009. YOLO + PaddleOCR이 느렸던 진짜 이유 — DLL 충돌을 피한 우회

| 항목 | 내용 |
|---|---|
| 날짜 | 2026-11 |
| 분야 | AI 서버 |
| 관련 | PR #1, [AI 분석 리포트](../report/AI_ONNX_REPORT.md) |

[목록으로](./README.md)

## 증상

사진 한 장에 10초 넘게 걸렸다. 당시에는 "둘이 충돌해서 느리다"고만 알았다.

## 추적

git 기록의 커밋 주석("DLL 충돌 방지")을 따라 같은 버전으로 재현했다.

## 원인

PyTorch와 Paddle이 `libiomp5md.dll`을 같은 이름, 다른 버전으로 들고 있다. Paddle을 먼저 불러오면 PyTorch의 `shm.dll`이 필요한 함수를 못 찾아 `WinError 127`. 이걸 피하려고 OCR을 **요청마다 새 프로세스로** 띄웠고, 병마다 세 방향으로 읽고, CPU 가속을 껐다. 느린 건 충돌이 아니라 이 우회 때문이었다.

## 해결

PyTorch와 Paddle을 모두 빼고 ONNX Runtime 하나로 (YOLO ONNX + RapidOCR). p50 10.5초 → 1.6초. [AI 분석 리포트](../report/AI_ONNX_REPORT.md)

## 교훈

"원래 느리다"고 넘긴 것도 재현해 보면 원인이 나온다. 우회 코드에는 비용이 숨어 있다.
