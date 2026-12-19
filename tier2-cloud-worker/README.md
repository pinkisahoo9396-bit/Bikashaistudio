# BIKASH AI STUDIO — Tier 2 & Tier 2.1 Real Free-First Open-Source Cloud AI Worker

Modular FastAPI worker serving open-source AI generation pipelines for **BIKASH AI STUDIO – ADYA SUPREME CINEMA ENGINE**:

- **Image Generation:** `black-forest-labs/FLUX.1-schnell` (Apache-2.0)
- **Video Generation:** `Lightricks/LTX-Video` & `Wan-AI/Wan2.1-T2V-1.3B` (Apache-2.0)
- **Voice Generation:** `hexgrad/Kokoro-82M` (Apache-2.0) — English & Hindi native, honest Odia fallback to verified local Android TTS
- **Lip-Sync:** `TMElyralab/MuseTalk` (MIT) — mandatory real-person likeness & voice consent verification

## Verified Free-First GPU Discovery Matrix (₹0.00 Cap)

| Provider | GPU & VRAM | Free Quota | Persistent HTTPS? | Deployment Method |
|---|---|---|---|---|
| **Hugging Face Spaces ZeroGPU** | NVIDIA RTX Pro 6000 Blackwell (48GB / 96GB) | 5 min/day free (verified account >30d, up to 2 Spaces) | **YES** (wakes on request) | Gradio SDK (`deploy/hf_zerogpu_app.py`) — Docker SDK does not get free ZeroGPU |
| **Modal Serverless GPU (Starter)** | NVIDIA T4 (16GB) / L4 (24GB) / A10G (24GB) | $30/mo free credits (scales to zero, no upfront card) | **YES** (`@modal.asgi_app`) | `modal deploy deploy/modal_asgi_app.py` |
| **Kaggle Notebooks** | Dual NVIDIA T4 (`T4 x2`, 30GB; P100 retired) | 30 hrs/week (12h max batch session) | **NO** (temporary batch only) | Batch Kaggle kernel only |
| **Google Colab Free** | NVIDIA Tesla T4 (15GB) | Dynamic/unpublished capacity | **NO** (temporary session only) | Interactive notebook only |
| **Self-Hosted NVIDIA GPU** | Owner RTX 3060/4060 Ti/4090 (12–24GB) | Unlimited local compute (₹0 cloud fees) | **YES** (behind TLS proxy) | `Dockerfile` + NVIDIA Container Toolkit |

## Security Rules

1. **Default Budget Cap: ₹0.00** — never activates paid cloud GPU without explicit Owner approval.
2. **Server-Side Secrets Only** — configure `TIER2_WORKER_AUTH_TOKENS` (>=16 random chars) via Hugging Face Space Secrets, Modal Secrets (`bikash-tier2-secrets`), or host environment. Never hardcode tokens in APK, GitHub, or logs.
3. **HTTPS Only** — Android client enforces strict public HTTPS + SSRF/loopback/metadata blocking.

## Pre-Flight Audit, Tests & Live Model Verification

```bash
# 1. Automated worker + Tier 2.1 test suite (13/13)
python3 -m unittest discover -s tier2-cloud-worker/tests -v

# 2. Pre-flight GPU, Auth, Storage & Discovery check
python3 tier2-cloud-worker/deploy/startup_check.py

# 3. Real Model Verification against Owner's deployed HTTPS worker (never fakes outputs)
TIER2_WORKER_HTTPS_URL="https://your-deployed-worker" \
TIER2_VERIFY_BEARER_TOKEN="<server-secret>" \
python3 -m tier2_worker.live_verifier
```
