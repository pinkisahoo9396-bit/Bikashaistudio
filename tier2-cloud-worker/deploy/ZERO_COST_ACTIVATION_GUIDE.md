# BIKASH AI STUDIO — Tier 2 Free-First Cloud GPU Activation Guide (₹0.00 Cap)

This guide activates the **existing** `/tier2-cloud-worker` FastAPI GPU worker on authorized zero-cost infrastructure without enabling paid billing or embedding secrets in the Android APK or GitHub.

---

## 1. Generate a Strong Owner-Controlled Bearer Token (Never Commit to Git)

```bash
python3 -c "import secrets; print(secrets.token_urlsafe(32))"
```

Keep this token strictly in your cloud host's secret vault (`TIER2_WORKER_AUTH_TOKENS`) and enter it inside **BIKASH AI STUDIO → Tier 2 GPU Control Center** (stored locally in Android `EncryptedSharedPreferences`).

---

## 2. Authorized Deployment Options (Strict ₹0.00 Budget Honesty)

### Option A (True Zero-Card Free Tier): Hugging Face Spaces ZeroGPU (Gradio SDK)
- **Billing / Eligibility:** No credit card required for free ZeroGPU tier (verified Hugging Face account >30 days old; free daily ZeroGPU quota with 24h rolling reset; Gradio SDK mandatory — Docker SDK does not receive free ZeroGPU).
- **Persistent HTTPS Endpoint:** Yes (`https://<your-space-slug>.hf.space`, wakes on request).
- **Steps:**
  1. Create a Hugging Face Space with **SDK = Gradio** and **Hardware = ZeroGPU (Free)**.
  2. Upload `/tier2-cloud-worker` and configure `app_file: deploy/hf_zerogpu_app.py` in the Space `README.md` YAML header.
  3. In **Space Settings → Variables and Secrets**, add:
     - `TIER2_WORKER_AUTH_TOKENS=<YOUR_32_CHAR_TOKEN>`
     - (Optional) `HF_TOKEN=<YOUR_HF_READ_TOKEN>` for gated model downloads.

### Option B (True Zero-Cloud-Billing): Authorized Self-Hosted NVIDIA GPU (Docker + HTTPS)
- **Billing / Eligibility:** ₹0.00 cloud API billing on Owner's own NVIDIA CUDA workstation/server (12GB–24GB VRAM).
- **Persistent HTTPS Endpoint:** Yes (behind Caddy, Nginx, or Cloudflare Tunnel TLS).
- **Steps:**
```bash
cd tier2-cloud-worker
docker build -t bikash-tier2-worker .
docker run --gpus all -p 127.0.0.1:7860:7860 \
  -e TIER2_WORKER_AUTH_TOKENS="<YOUR_32_CHAR_TOKEN>" \
  bikash-tier2-worker
```
Terminate TLS with Caddy, Nginx, or Cloudflare Tunnel so the Android app only connects over verified public `https://` (cleartext HTTP and private-IP SSRF targets are strictly blocked).

### Option C (Conditional Free-Credit Tier — Credit Card on File Required): Modal Starter ($30/mo Credits)
- **IMPORTANT BILLING CONDITION:** Modal Starter includes $30/month in free compute credits (`scaledown_window=60` scales to zero), **HOWEVER Modal strictly requires a valid credit card/payment method on file** (which may trigger a small reversible verification authorization, and usage beyond $30/month is billed pay-as-you-go unless you configure a hard workspace spend limit). Do **NOT** treat Modal as an unconditional no-card free tier. Only use if Owner explicitly accepts these terms and sets a strict `$0` overage spend limit.
```bash
pip install modal
modal setup
modal secret create bikash-tier2-secrets TIER2_WORKER_AUTH_TOKENS="<YOUR_32_CHAR_TOKEN>"
modal deploy tier2-cloud-worker/deploy/modal_asgi_app.py
```

### Temporary Batch-Only Experiments (No Permanent HTTPS Endpoint)
- **Kaggle GPU (30h/week Dual T4)** and **Google Colab Free (dynamic T4)** are temporary notebook sessions only and do **NOT** provide permanent HTTPS endpoints.

---

## 3. Live End-to-End Verification (Real PNG/WAV/MP4 + SHA-256 — Zero Fake Outputs)

Once deployed, run the built-in live verifier using environment variables (never pass tokens as CLI flags):

```bash
PYTHONPATH=tier2-cloud-worker \
TIER2_WORKER_HTTPS_URL="https://<YOUR_DEPLOYED_HTTPS_ENDPOINT>" \
TIER2_VERIFY_BEARER_TOKEN="<YOUR_32_CHAR_TOKEN>" \
python3 -m tier2_worker.live_verifier
```

Optional consent-gated MuseTalk verification (only when authorized likeness & voice consent exists):
```bash
TIER2_MUSETALK_CONSENT_REF="<OWNER_VERIFIED_CONSENT_ID>"
```

The verifier saves real generated binaries and `verification_outputs/live_verification_report.json` with exact file sizes, codecs, durations, and SHA-256 checksums. Only genuine validated outputs receive `LIVE VERIFIED`.
