"""
기능: 사진 분석 (AI 서버, 운영)
하는 일: YOLO 모델(.pt)을 ONNX로 바꾼다

Version3.pt → Version3.onnx. 개발 PC에서 한 번만 돌린다 (ultralytics 필요, 서버에는 필요 없음)."""
from ultralytics import YOLO
YOLO("model/Version3.pt").export(format="onnx", imgsz=640, opset=17)
