"""Modal Serverless GPU Deployment Wrapper ($30/mo Free Starter Credits, Scales to Zero).

Deploy command (under Owner's authorized Modal account with $0 overage cap):
  1. modal secret create bikash-tier2-secrets TIER2_WORKER_AUTH_TOKENS=<strong-random-32-char-token>
  2. modal deploy tier2-cloud-worker/deploy/modal_asgi_app.py
"""

from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
if str(ROOT) not in sys.path:
    sys.path.insert(0, str(ROOT))

try:
    import modal  # type: ignore
except ImportError:  # pragma: no cover - modal SDK installed only when Owner deploys
    modal = None


def build_modal_app():
    if modal is None:
        raise RuntimeError("Install Modal CLI ('pip install modal') in an authorized deployment environment.")

    image = (
        modal.Image.debian_slim(python_version="3.11")
        .pip_install(
            "fastapi>=0.115.0",
            "uvicorn[standard]>=0.30.6",
            "pydantic>=2.9.0",
            "torch>=2.4.0",
            "diffusers>=0.32.0",
            "transformers>=4.46.0",
            "accelerate>=1.0.0",
            "sentencepiece>=0.2.0",
            "pillow>=10.4.0",
            "huggingface_hub>=0.26.0",
            "kokoro>=0.9.2",
            "soundfile>=0.12.1",
            "imageio[ffmpeg]>=2.35.0",
        )
        .add_local_dir(str(ROOT), remote_path="/srv/tier2-worker")
    )

    modal_app = modal.App("bikash-ai-studio-tier2-worker")

    @modal_app.function(
        image=image,
        gpu="L4",  # 24GB VRAM — fits FLUX.1-schnell, LTX-Video, Wan 2.1 1.3B, Kokoro TTS & MuseTalk
        scaledown_window=60,  # Scales to zero after 60s idle to protect free $30/mo credit budget
        secrets=[modal.Secret.from_name("bikash-tier2-secrets")],
    )
    @modal.asgi_app()
    def fastapi_app():
        sys.path.insert(0, "/srv/tier2-worker")
        from app import create_app

        return create_app()

    return modal_app


app = build_modal_app() if modal is not None else None
