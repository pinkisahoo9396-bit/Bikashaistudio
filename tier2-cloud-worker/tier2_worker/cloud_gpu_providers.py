"""Independent Free-First Cloud GPU Discovery & Policy Auditors (Verified 2026 Specs, Zero Quota Bypass)."""

from __future__ import annotations

import os
from typing import Any, Dict, List

from .models import CloudGpuProviderAudit, GpuHardwareInfo, Tier2TruthStatus


class CloudGpuProviderRegistry:
    """Audits all 5 legitimate free-first Cloud GPU options honestly, distinguishing persistent vs temporary endpoints."""

    def audit_all_providers(self, local_gpu: GpuHardwareInfo) -> List[CloudGpuProviderAudit]:
        hf_token_present = bool(os.environ.get("HF_TOKEN", "").strip())
        hf_space_url = os.environ.get("TIER2_HF_SPACE_URL", "").strip()
        kaggle_configured = bool(os.environ.get("KAGGLE_USERNAME", "").strip() and os.environ.get("KAGGLE_KEY", "").strip())
        colab_endpoint = os.environ.get("TIER2_COLAB_HTTPS_ENDPOINT", "").strip()
        self_hosted_endpoint = os.environ.get("TIER2_SELF_HOSTED_HTTPS_URL", "").strip()
        modal_configured = bool(os.environ.get("TIER2_MODAL_HTTPS_URL", "").strip() or os.environ.get("MODAL_TOKEN_ID", "").strip())

        return [
            CloudGpuProviderAudit(
                provider_id="hf_spaces_zerogpu",
                provider_name="Hugging Face Spaces ZeroGPU (Gradio SDK)",
                free_tier_eligible=True,
                free_quota_summary="Published daily free personal GPU quota: 5 min/day (24h rolling reset); up to 2 free ZeroGPU Spaces for verified accounts >30 days old. Quota/availability may change by platform policy.",
                runtime_limits="Gradio SDK required (@spaces.GPU — Docker SDK does not get free ZeroGPU); strict per-call GPU slice timeout; sleeps when idle.",
                gpu_hardware_tier="NVIDIA RTX Pro 6000 Blackwell (48GB VRAM Large / 96GB Xlarge)",
                gpu_currently_available=bool(hf_space_url and hf_token_present),
                compatible_models=["FLUX.1-schnell", "LTX-Video", "Wan 2.1 1.3B", "Kokoro TTS", "MuseTalk"],
                storage_limits="50GB ephemeral Space disk; outputs return over HTTPS & persist in Firebase/client storage.",
                auth_requirements="Verified HF account (>30d) + Space Secret TIER2_WORKER_AUTH_TOKENS (server-side only).",
                license_and_tos_notes="Persistent HTTPS Space URL (wakes on request). Strictly honors HF ToS & daily ZeroGPU quota.",
                truth_status=(
                    Tier2TruthStatus.CONFIGURED.value
                    if (hf_space_url and hf_token_present)
                    else Tier2TruthStatus.OWNER_SETUP_REQUIRED.value
                ),
                estimated_cost_inr=0.0,
                blocker_reason=(
                    None
                    if (hf_space_url and hf_token_present)
                    else "OWNER_SETUP_REQUIRED: Deploy deploy/hf_zerogpu_app.py to a Gradio ZeroGPU Space and set TIER2_WORKER_AUTH_TOKENS in Space Secrets."
                ),
            ),
            CloudGpuProviderAudit(
                provider_id="free_credit_gpu_grants",
                provider_name="Modal Serverless GPU ($30/mo Starter Credits — Card on File Required)",
                free_tier_eligible=True,
                free_quota_summary="$30/month free Starter compute credits (resets monthly, billed per active GPU-second, scales to zero). IMPORTANT: Valid credit card/payment method is required on file even for Starter; set a hard $0 net overage spend limit to protect ₹0.00 budget.",
                runtime_limits="Payment method required on file (may trigger small reversible verification auth). Hard workspace spend limit must be set to prevent any post-credit billing.",
                gpu_hardware_tier="NVIDIA T4 (16GB) / L4 (24GB) / A10G (24GB VRAM)",
                gpu_currently_available=modal_configured,
                compatible_models=["FLUX.1-schnell", "LTX-Video", "Wan 2.1 1.3B", "Kokoro TTS", "MuseTalk"],
                storage_limits="Ephemeral container + optional Modal Volume + HTTPS artifact download.",
                auth_requirements="Owner Modal account + payment method on file + hard $0 overage spend limit + modal secret create bikash-tier2-secrets TIER2_WORKER_AUTH_TOKENS=... (zero secrets in APK).",
                license_and_tos_notes="Persistent HTTPS ASGI endpoint (scales to zero when idle). Conditional free-credit tier — NOT a no-card free service.",
                truth_status=(
                    Tier2TruthStatus.CONFIGURED.value
                    if modal_configured
                    else Tier2TruthStatus.OWNER_SETUP_REQUIRED.value
                ),
                estimated_cost_inr=0.0,
                blocker_reason=(
                    None
                    if modal_configured
                    else "OWNER_SETUP_REQUIRED: Run 'modal deploy deploy/modal_asgi_app.py' under Owner's free Starter Modal account."
                ),
            ),
            CloudGpuProviderAudit(
                provider_id="kaggle_notebooks_gpu",
                provider_name="Kaggle Notebooks (Free Batch GPU — Temporary Session Only)",
                free_tier_eligible=True,
                free_quota_summary="Indicative ~30 hours/week free GPU quota (e.g., Dual T4; availability and quota can change and are NOT a guaranteed fixed entitlement).",
                runtime_limits="Max 12h batch session, ~20m idle timeout. NO permanent HTTPS endpoint — temporary batch notebook jobs only.",
                gpu_hardware_tier="NVIDIA Tesla T4 x2 (15GB VRAM × 2 = 30GB)",
                gpu_currently_available=kaggle_configured,
                compatible_models=["FLUX.1-schnell (FP8)", "LTX-Video (2B)", "Wan 2.1 1.3B", "Kokoro TTS", "MuseTalk"],
                storage_limits="20GB persistent /kaggle/working + 73GB temp disk.",
                auth_requirements="Verified phone Kaggle account + server-side KAGGLE_USERNAME / KAGGLE_KEY.",
                license_and_tos_notes="Batch queue execution only (never claims permanent HTTPS endpoint; strictly follows Kaggle ToS).",
                truth_status=(
                    Tier2TruthStatus.CONFIGURED.value
                    if kaggle_configured
                    else Tier2TruthStatus.OWNER_SETUP_REQUIRED.value
                ),
                estimated_cost_inr=0.0,
                blocker_reason=(
                    None
                    if kaggle_configured
                    else "OWNER_SETUP_REQUIRED: Temporary notebook batch only (no permanent HTTPS endpoint); needs Owner Kaggle credentials."
                ),
            ),
            CloudGpuProviderAudit(
                provider_id="google_colab_free_gpu",
                provider_name="Google Colab (Free Tier T4 — Temporary Session Only)",
                free_tier_eligible=True,
                free_quota_summary="Best-effort dynamic free GPU (T4 may be available when capacity allows; NO guaranteed GPU allocation or fixed weekly hours).",
                runtime_limits="Up to ~12h max; disconnects on idle or browser close. NO permanent HTTPS endpoint.",
                gpu_hardware_tier="NVIDIA Tesla T4 (15GB VRAM)",
                gpu_currently_available=bool(colab_endpoint),
                compatible_models=["FLUX.1-schnell (quantized)", "Wan 2.1 1.3B", "Kokoro TTS", "MuseTalk"],
                storage_limits="Ephemeral VM disk (~78GB); session-only.",
                auth_requirements="Interactive Owner Google session; temporary manual notebook runs only.",
                license_and_tos_notes="Temporary interactive notebook only (never claims permanent HTTPS endpoint; obeys Colab ToS).",
                truth_status=(
                    Tier2TruthStatus.CONFIGURED.value
                    if colab_endpoint
                    else Tier2TruthStatus.OWNER_SETUP_REQUIRED.value
                ),
                estimated_cost_inr=0.0,
                blocker_reason=(
                    None
                    if colab_endpoint
                    else "OWNER_SETUP_REQUIRED: Temporary interactive notebook only (no permanent HTTPS endpoint)."
                ),
            ),
            CloudGpuProviderAudit(
                provider_id="self_hosted_authorized_gpu",
                provider_name="Authorized Self-Hosted NVIDIA GPU Worker (Docker)",
                free_tier_eligible=True,
                free_quota_summary="Unlimited compute on Owner's own NVIDIA GPU workstation/server (₹0.00 cloud API billing).",
                runtime_limits="No third-party session timeout; bounded only by Owner's local VRAM, power, and disk quota.",
                gpu_hardware_tier=local_gpu.gpu_name if local_gpu.gpu_available else "Owner NVIDIA RTX 3060/4060 Ti/4090 (12GB–24GB VRAM)",
                gpu_currently_available=local_gpu.gpu_available or bool(self_hosted_endpoint),
                compatible_models=["FLUX.1-schnell", "LTX-Video", "Wan 2.1 1.3B", "Kokoro TTS", "MuseTalk"],
                storage_limits="Local NVMe/SSD bounded by Worker ResourceMonitor quota.",
                auth_requirements="Docker + NVIDIA Container Toolkit + TLS/HTTPS reverse proxy + TIER2_WORKER_AUTH_TOKENS.",
                license_and_tos_notes="Persistent HTTPS endpoint when hosted behind Caddy/Nginx/Cloudflare Tunnel. 100% Apache-2.0/MIT stack.",
                truth_status=(
                    Tier2TruthStatus.CONFIGURED.value
                    if (local_gpu.gpu_available or self_hosted_endpoint)
                    else Tier2TruthStatus.OWNER_SETUP_REQUIRED.value
                ),
                estimated_cost_inr=0.0,
                blocker_reason=(
                    None
                    if (local_gpu.gpu_available or self_hosted_endpoint)
                    else "OWNER_SETUP_REQUIRED: No local NVIDIA GPU detected; deploy Dockerfile on Owner's CUDA workstation behind HTTPS."
                ),
            ),
        ]

    def discovery_matrix(self, local_gpu: GpuHardwareInfo) -> List[Dict[str, Any]]:
        """Extended Tier 2.1 discovery metadata including explicit persistent HTTPS endpoint & deployment method."""
        persistent_map = {
            "hf_spaces_zerogpu": (True, "Gradio SDK Space (deploy/hf_zerogpu_app.py)"),
            "free_credit_gpu_grants": (True, "Modal Serverless ASGI (modal deploy deploy/modal_asgi_app.py)"),
            "kaggle_notebooks_gpu": (False, "Batch Notebook Kernel Only (No Permanent HTTPS Endpoint)"),
            "google_colab_free_gpu": (False, "Interactive Notebook Session Only (No Permanent HTTPS Endpoint)"),
            "self_hosted_authorized_gpu": (True, "Docker + NVIDIA Runtime + TLS Reverse Proxy (Dockerfile)"),
        }
        rows: List[Dict[str, Any]] = []
        for audit in self.audit_all_providers(local_gpu):
            persistent, deploy_method = persistent_map.get(audit.provider_id, (False, "Manual"))
            entry = audit.to_dict()
            entry["persistent_https_endpoint"] = persistent
            entry["deployment_method"] = deploy_method
            rows.append(entry)
        return rows
