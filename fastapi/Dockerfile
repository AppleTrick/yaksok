FROM python:3.11-slim

RUN apt-get update && apt-get install -y \
    libzbar0 \
    libgl1 \
    libglib2.0-0 \
    libgomp1 \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app
COPY requirements.txt .
# PyTorch는 CPU 전용판을 먼저 깐다. 그냥 두면 ultralytics가 PyPI 기본판을 끌어오는데,
# ARM 리눅스용 기본판은 GPU 라이브러리(nvidia 3.3GB, triton 0.9GB)까지 받는다. 이 서버에는 GPU가 없다.
RUN pip install --no-cache-dir torch torchvision --index-url https://download.pytorch.org/whl/cpu
RUN pip install --no-cache-dir -r requirements.txt

COPY . .

EXPOSE 8000
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000"]
