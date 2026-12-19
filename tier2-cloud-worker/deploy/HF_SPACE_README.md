---
title: Bikash AI Studio Tier 2 ZeroGPU Worker
emoji: 🎬
colorFrom: indigo
colorTo: amber
sdk: gradio
sdk_version: "5.9.1"
python_version: "3.11"
app_file: deploy/hf_zerogpu_app.py
suggested_hardware: zero-a10g
pinned: false
license: apache-2.0
short_description: Zero-cost open-source FLUX, LTX, Wan 2.1, Kokoro & MuseTalk FastAPI/Gradio worker
---

# BIKASH AI STUDIO — Tier 2 Free-First Cloud GPU Worker (₹0.00 Cap)

## Exact Zero-Cost Hugging Face Space Deployment Steps
Upload the contents of `tier2-cloud-worker/` (or extract `BIKASH_TIER2_HF_ZEROGPU_SPACE_BUNDLE.zip`) to your **Hugging Face Space** configured with:
- **SDK:** `Gradio 5.9.1` (mandatory for Free ZeroGPU — do NOT use Docker SDK)
- **Hardware:** `ZeroGPU (Free)` (₹0.00, no credit card required; dynamic NVIDIA H200 / A10G slice)
- **Root Files in Space:**
  1. `README.md` (copied from `deploy/HF_SPACE_README.md`)
  2. `requirements.txt` (copied from `deploy/requirements-hf-zerogpu.txt`)
  3. `packages.txt` (copied from `deploy/packages.txt` — installs `espeak-ng` for Kokoro Hindi/English TTS & `ffmpeg` for HLS/DASH muxing)

## Model Licensing & Minimum VRAM
- `black-forest-labs/FLUX.1-schnell`: **Apache-2.0** (min 12 GB VRAM)
- `Lightricks/LTX-Video`: **LTXV Open Weights License** (custom open-weights license, min 12 GB VRAM)
- `Wan-AI/Wan2.1-T2V-1.3B-Diffusers`: **Apache-2.0** (min 10 GB VRAM)
- `hexgrad/Kokoro-82M`: **Apache-2.0** (min 2 GB VRAM / CPU; Odia falls back to verified local Android TTS)
- `TMElyralab/MuseTalk`: **MIT** (min 8 GB VRAM + mandatory real-person likeness & voice consent guard)

## Required Space Secret (Set in Hugging Face Space Settings -> Variables and Secrets)
- `TIER2_WORKER_AUTH_TOKENS` — Strong 32+ character Bearer token (generate locally with `python3 -c "import secrets; print(secrets.token_urlsafe(32))"` or via BIKASH AI STUDIO Owner Setup Assistant; **never paste passwords, OTPs, or secrets in chat or commit to Git**).
- `HF_TOKEN` *(optional)* — Read-only Hugging Face token if pulling gated weights.

## Obtain Your HTTPS Endpoint, Configure `TIER2_WORKER_URL` & Run Acceptance Probe
1. After Space build shows **Running**, open the top-right Space menu (**⋮ -> Embed this Space**) and copy the **Direct URL**: `https://<username>-<space-name>.hf.space`.
2. In **BIKASH AI STUDIO -> AI CEO -> Tier 2 GPU Control Center**, save that HTTPS URL (`TIER2_WORKER_URL`) and Bearer token, or run locally:
   ```bash
   TIER2_WORKER_URL="https://<username>-<space-name>.hf.space" \
   TIER2_WORKER_AUTH_TOKENS="<your-token>" \
   python3 tier2-cloud-worker/deploy/live_gpu_acceptance_probe.py
   ```

## Exposed Verified Endpoints (`@spaces.GPU` Enabled for Inference)
- `GET /health` (`?probe_gpu=true`) — GPU VRAM, auth status, ₹0.00 budget guard, and per-model readiness.
- `GET /v1/models`, `GET /v1/providers` — Bearer-authenticated model & 5-provider readiness inspection.
- `POST /v1/generate/image`, `/v1/generate/video`, `/v1/generate/voice`, `/v1/generate/lipsync` — Bearer-authenticated real inference routes (`IMAGE`/`VIDEO`/`LIP_SYNC` wrapped in `@spaces.GPU(duration=120)`).
- `GET /v1/jobs/{job_id}/result` — Path-confined binary output download with SHA-256 verification.
