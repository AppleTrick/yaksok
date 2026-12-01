# 006. PNG(RGBA) 이미지 업로드 시 500 에러

| 항목 | 내용 |
|---|---|
| 날짜 | 2026-06 |
| 분야 | AI 서버 |
| 관련 | 없음 |

[목록으로](./README.md)

## 증상

`/ai/v1/analyze2`에 투명 채널 있는 PNG를 올리면 `OSError: cannot write mode RGBA as JPEG`로 크래시.

## 원인

`vision_service.py`가 정규화 이미지를 무조건 JPEG로 저장하는데, JPEG는 알파 채널을 지원하지 않는다.

## 해결

RGBA/팔레트 이미지를 흰 배경에 합성해 RGB로 변환 후 저장. JPEG/PNG 둘 다 정상 확인.

## 교훈

이미지 입력은 포맷·색공간이 제각각이다. 외부에서 들어오는 이미지는 처리 전 색공간 정규화가 필요하다.
