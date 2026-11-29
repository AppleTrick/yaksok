"""
기능: 사진 분석 (AI 서버, 운영)
하는 일: YOLO(ONNX)로 병을 찾고 RapidOCR로 글자를 읽어 제품 이름 후보를 만든다
연결: main_onnx, product_matcher, model/Version3.onnx
주의: 점수 기준(MIN_CANDIDATE_SCORE, CONFIRM_SCORE, CONFIRM_MARGIN)이 코드에 박혀 있다

YOLO(ONNX) → RapidOCR(PP-OCRv5 한국어 ONNX) → 제품명 맞추기.

YOLO가 찾는 것은 알약이 아니라 영양제 병·상자다. 찾은 것 안의 글자만 읽는다.
병을 못 찾거나 이름을 읽을 수 없으면 추측하지 않고 판별 불가로 답한다.

PyTorch도 Paddle도 올라오지 않는다. 실행기는 onnxruntime 하나라서
두 프레임워크가 OpenMP DLL을 두고 충돌하던 문제가 생기지 않는다.
"""
import io
import os
import time
from typing import List, Tuple

import cv2
import numpy as np
import onnxruntime as ort
from PIL import Image, ImageOps
from rapidocr import EngineType, LangDet, LangRec, ModelType, OCRVersion, RapidOCR

from app.scan.product_matcher import Line, ProductMatcher

MODEL_PATH = os.environ.get("YOLO_ONNX_PATH", os.path.join(os.path.dirname(__file__), "..", "..", "model", "Version3.onnx"))
ORT_THREADS = int(os.environ.get("ORT_THREADS", "2"))
MAX_PIXELS = 40_000_000          # 압축 폭탄 방지: 이보다 큰 사진은 풀지 않는다
MAX_SIDE = 2000                  # 긴 변을 줄여 요청마다 쓰는 메모리를 묶는다
CROP_PADDING = 15
MIN_OCR_SCORE = 0.5
# 점수가 높고 2위와도 벌어져야 이름을 확정한다. 점수만 보면 "공스킨 비타민C"를
# "공스킨 비타민D"(0.936 대 0.934)로 확정하는 일이 생겼다. 나머지는 사용자가 후보에서 고른다.
CONFIRM_SCORE = 0.6
CONFIRM_MARGIN = 0.1
# 이보다 낮으면 읽은 글자로는 제품을 알 수 없다고 보고 후보를 내지 않는다 (알약·블리스터 뒷면 등)
MIN_CANDIDATE_SCORE = 0.35
ALLOWED_FORMATS = {"JPEG", "MPO", "PNG", "WEBP"}   # MPO: 휴대폰이 JPEG 확장자로 저장하는 형식

Image.MAX_IMAGE_PIXELS = MAX_PIXELS


class InvalidImage(ValueError):
    """사진이 아니거나 읽을 수 없는 파일"""
    pass


def usable(candidates: list) -> list:
    """점수가 기준을 넘는 후보만 남긴다"""
    return [c for c in candidates if c["score"] >= MIN_CANDIDATE_SCORE]


def confirmed_name(candidates: list) -> str:
    """1등이 충분히 높고 2등과 차이가 나면 그 이름, 아니면 빈 글자"""
    if not candidates or candidates[0]["score"] < CONFIRM_SCORE:
        return ""
    if len(candidates) > 1 and candidates[0]["score"] - candidates[1]["score"] < CONFIRM_MARGIN:
        return ""
    return candidates[0]["name"]


def decode(data: bytes) -> np.ndarray:
    """파일 이름이나 Content-Type이 아니라 실제 내용으로 형식을 판단한다."""
    try:
        with Image.open(io.BytesIO(data)) as im:
            if im.format not in ALLOWED_FORMATS:
                raise InvalidImage("JPEG, PNG, WebP 사진만 분석할 수 있습니다")
            if im.width * im.height > MAX_PIXELS:
                raise InvalidImage("사진이 너무 큽니다")
            im.draft("RGB", (MAX_SIDE, MAX_SIDE))
            rgb = ImageOps.exif_transpose(im).convert("RGB")
    except InvalidImage:
        raise
    except Exception as e:
        raise InvalidImage("사진을 읽을 수 없습니다") from e
    rgb.thumbnail((MAX_SIDE, MAX_SIDE))
    return cv2.cvtColor(np.asarray(rgb), cv2.COLOR_RGB2BGR)


def group_rows(items) -> list:
    """글자 조각을 같은 높이끼리 묶어 한 줄로 만든다.
    성분표는 "비타민C | 1,000mg | 100%"처럼 칸마다 따로 읽히므로, 세로 가운데가 글자 높이의 절반 안이면 같은 줄로 본다.
    items: [(글자, 점수, 네 꼭짓점 [[x,y]...])]"""
    pieces = []
    for text, score, quad in items:
        q = np.asarray(quad, dtype=float)
        pieces.append({"text": text, "score": float(score), "x": float(q[:, 0].min()),
                       "y": float(q[:, 1].mean()), "h": float(max(1.0, q[:, 1].max() - q[:, 1].min()))})
    pieces.sort(key=lambda p: p["y"])
    rows = []
    for p in pieces:
        row = rows[-1] if rows else None
        if row and abs(p["y"] - row["y"]) <= max(row["h"], p["h"]) / 2:
            row["parts"].append(p)
            row["y"] = sum(q["y"] for q in row["parts"]) / len(row["parts"])
            row["h"] = max(row["h"], p["h"])
        else:
            rows.append({"parts": [p], "y": p["y"], "h": p["h"]})
    out = []
    for row in rows:
        parts = sorted(row["parts"], key=lambda q: q["x"])
        out.append({"text": " ".join(q["text"] for q in parts), "score": round(min(q["score"] for q in parts), 3),
                    "y": row["y"]})
    return out


class OnnxPipeline:
    """병 찾기, 글자 읽기, 이름 맞추기를 묶은 분석기"""
    def __init__(self):
        """YOLO, OCR, 제품 이름 목록을 올린다"""
        options = ort.SessionOptions()
        options.intra_op_num_threads = ORT_THREADS
        self.yolo = ort.InferenceSession(MODEL_PATH, options, providers=["CPUExecutionProvider"])
        self.yolo_input = self.yolo.get_inputs()[0].name
        self.ocr = RapidOCR(params={
            "Det.engine_type": EngineType.ONNXRUNTIME, "Det.lang_type": LangDet.CH,
            "Det.model_type": ModelType.MOBILE, "Det.ocr_version": OCRVersion.PPOCRV5,
            "Rec.engine_type": EngineType.ONNXRUNTIME, "Rec.lang_type": LangRec.KOREAN,
            "Rec.model_type": ModelType.MOBILE, "Rec.ocr_version": OCRVersion.PPOCRV5,
            "Global.use_cls": False,
            "EngineConfig.onnxruntime.intra_op_num_threads": ORT_THREADS,
        })
        self.matcher = ProductMatcher.load()

    def warm_up(self):
        """첫 사용자가 느린 요청을 겪지 않도록 실제 연산을 한 번 돌려 둔다."""
        img = np.full((640, 640, 3), 255, np.uint8)
        cv2.putText(img, "VITAMIN C 1000", (40, 320), cv2.FONT_HERSHEY_SIMPLEX, 2, (0, 0, 0), 4)
        self._detect(img)
        self._read(img)

    def _detect(self, img, conf=0.25, iou=0.45) -> List[Tuple[Tuple[int, int, int, int], float]]:
        """640 크기로 맞춰 병 상자를 찾는다 (겹치는 상자는 하나로)"""
        h, w = img.shape[:2]
        s = 640 / max(h, w)
        nh, nw = int(round(h * s)), int(round(w * s))
        top, left = (640 - nh) // 2, (640 - nw) // 2
        canvas = np.full((640, 640, 3), 114, np.uint8)
        canvas[top:top + nh, left:left + nw] = cv2.resize(img, (nw, nh))
        x = canvas[:, :, ::-1].transpose(2, 0, 1)[None].astype(np.float32) / 255.0
        out = self.yolo.run(None, {self.yolo_input: x})[0][0]
        scores = out[4:].max(axis=0)
        keep = scores > conf
        cx, cy, bw, bh = out[:4, keep]
        boxes = np.stack([(cx - bw / 2 - left) / s, (cy - bh / 2 - top) / s, bw / s, bh / s], 1)
        picked = cv2.dnn.NMSBoxes(boxes.tolist(), scores[keep].tolist(), conf, iou)
        result = []
        for i in np.array(picked).flatten():
            x0, y0, bw_, bh_ = boxes[i]
            box = (int(max(0, x0)), int(max(0, y0)), int(min(w, x0 + bw_)), int(min(h, y0 + bh_)))
            if box[2] > box[0] and box[3] > box[1]:
                result.append((box, float(scores[keep][i])))
        return sorted(result, key=lambda r: -r[1])

    def _ocr(self, img):
        """글자 줄과 자신감, 글자 높이를 읽는다"""
        r = self.ocr(img)
        if not r.txts:
            return []
        return [(Line(t, float(c), float(np.linalg.norm(np.array(b[3]) - np.array(b[0])))), np.array(b, dtype=float))
                for t, c, b in zip(r.txts, r.scores, r.boxes) if c >= MIN_OCR_SCORE]

    @staticmethod
    def _quality(items) -> float:
        """잘 읽힌 글자가 얼마나 되는지 점수"""
        return sum(line.score * len(line.text) for line, _ in items if line.score >= 0.8)

    def _read(self, img):
        """똑바로 읽어 보고, 거의 못 읽었을 때만 옆으로 돌려 다시 읽는다."""
        h, w = img.shape[:2]
        best = self._ocr(img)
        if self._quality(best) >= 25:
            return best
        for code in (cv2.ROTATE_90_CLOCKWISE, cv2.ROTATE_90_COUNTERCLOCKWISE):
            items = self._ocr(cv2.rotate(img, code))
            if self._quality(items) > self._quality(best) * 1.3:
                best = [(line, self._unrotate(quad, code, w, h)) for line, quad in items]
        return best

    @staticmethod
    def _unrotate(quad, code, w, h):
        """돌려서 읽은 좌표를 원래 사진 좌표로"""
        x, y = quad[:, 0].copy(), quad[:, 1].copy()
        if code == cv2.ROTATE_90_CLOCKWISE:
            return np.stack([y, h - x], 1)
        return np.stack([w - y, x], 1)

    def read_label(self, data: bytes) -> dict:
        """성분표(영양·기능정보) 사진 전체를 읽어 줄 단위로 돌려준다. 병 찾기는 하지 않는다."""
        t0 = time.perf_counter()
        img = decode(data)
        h, w = img.shape[:2]
        rows = group_rows([(line.text, line.score, quad) for line, quad in self._read(img)])
        return {
            "success": True,
            "lines": [{"text": r["text"], "score": r["score"], "y": round(r["y"] / h, 4)} for r in rows],
            "timings_ms": {"total": round((time.perf_counter() - t0) * 1000)},
        }

    def analyze(self, data: bytes) -> dict:
        """사진 한 장을 분석해 병마다 후보와 걸린 시간을 돌려준다"""
        t0 = time.perf_counter()
        img = decode(data)
        h, w = img.shape[:2]
        t1 = time.perf_counter()
        detections = self._detect(img)
        t2 = time.perf_counter()

        results, ocr_s, match_s = [], 0.0, 0.0

        def add(box: tuple, conf: float, items, dx: int, dy: int):
            """병 하나의 결과를 붙인다"""
            nonlocal match_s
            t = time.perf_counter()
            candidates = usable(self.matcher.match([line for line, _ in items]))
            match_s += time.perf_counter() - t
            x0, y0, x1, y1 = box
            results.append({
                "box": [x0 / w, y0 / h, x1 / w, y1 / h],
                "confidence": round(conf, 3),
                "product_name": confirmed_name(candidates),
                "ocr_text": "\n".join(line.text for line, _ in items),
                "candidates": candidates,
                "texts": [{"text": line.text, "score": round(line.score, 3),
                           "quad": [[round((px + dx) / w, 4), round((py + dy) / h, 4)] for px, py in quad]}
                          for line, quad in items],
            })

        for box, conf in detections:
            x0, y0 = max(0, box[0] - CROP_PADDING), max(0, box[1] - CROP_PADDING)
            t = time.perf_counter()
            items = self._read(img[y0:box[3] + CROP_PADDING, x0:box[2] + CROP_PADDING])
            ocr_s += time.perf_counter() - t
            add(box, conf, items, x0, y0)

        ms = lambda s: round(s * 1000)
        return {
            "success": True,
            "message": "ok" if results else "영양제 병이나 상자를 찾지 못했습니다",
            "step": "ONNX",
            "analysis_results": results,
            "timings_ms": {"decode": ms(t1 - t0), "detect": ms(t2 - t1), "ocr": ms(ocr_s), "match": ms(match_s),
                           "total": ms(time.perf_counter() - t0)},
        }
