FROM python:3.11-slim

WORKDIR /srv/tier2-worker

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    TIER2_STATE_DIR=/srv/tier2-worker/state

COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY app.py .
COPY tier2_worker ./tier2_worker
COPY deploy ./deploy

EXPOSE 7860

HEALTHCHECK --interval=30s --timeout=5s --start-period=15s --retries=3 \
  CMD python3 -c "import urllib.request; urllib.request.urlopen('http://127.0.0.1:7860/health', timeout=4)" || exit 1

# Never hardcode TIER2_WORKER_AUTH_TOKENS in the image; inject via Space Secrets / Modal Secrets / host env.
CMD ["uvicorn", "app:app", "--host", "0.0.0.0", "--port", "7860"]
