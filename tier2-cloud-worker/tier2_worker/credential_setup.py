"""CSPRNG Bearer Token Generator & Automatic Best-Eligible Zero-Cost GPU Selector."""

from __future__ import annotations

import secrets
from typing import Any, Dict, List

from .cloud_gpu_providers import CloudGpuProviderRegistry
from .models import GpuHardwareInfo


def generate_secure_bearer_token(num_bytes: int = 32) -> str:
    """Generates a cryptographically strong URL-safe Bearer token (>=43 chars). Never logged."""
    safe_bytes = max(24, min(num_bytes, 64))
    return f"bk_t2_{secrets.token_urlsafe(safe_bytes)}"


def mask_token_for_display(token: str) -> str:
    cleaned = token.strip()
    if len(cleaned) < 12:
        return "****"
    return f"{cleaned[:6]}...{cleaned[-4:]} ({len(cleaned)} chars)"


def select_best_zero_cost_gpu_option(local_gpu: GpuHardwareInfo) -> Dict[str, Any]:
    """Automatically ranks all 5 free GPU options by persistent HTTPS support, VRAM, and ₹0.00 cap."""
    registry = CloudGpuProviderRegistry()
    matrix: List[Dict[str, Any]] = registry.discovery_matrix(local_gpu)

    # Priority order:
    # 1. Active local NVIDIA GPU if physically present on host
    # 2. Persistent free HTTPS serverless GPU (HF Spaces ZeroGPU 48GB/96GB or Modal Starter $30/mo L4 24GB)
    # 3. Temporary batch/interactive experiments only (Kaggle T4x2 / Colab T4) — explicitly flagged non-permanent
    if local_gpu.gpu_available and local_gpu.vram_free_mb >= 10000:
        selected = next((m for m in matrix if m["provider_id"] == "self_hosted_authorized_gpu"), matrix[0])
        reason = f"Local CUDA GPU detected ({local_gpu.gpu_name}, {local_gpu.vram_free_mb}MB free); zero cloud spend."
    else:
        configured_persistent = [
            m for m in matrix if m.get("persistent_https_endpoint") and m.get("truth_status") == "CONFIGURED"
        ]
        if configured_persistent:
            selected = configured_persistent[0]
            reason = f"Authorized persistent free GPU endpoint configured: {selected['provider_name']}."
        else:
            selected = next((m for m in matrix if m["provider_id"] == "free_credit_gpu_grants"), matrix[0])
            reason = (
                "No permanent free GPU credentials configured in this container. Recommended zero-cost persistent HTTPS targets: "
                "(1) Modal Starter ($30/mo free L4 24GB ASGI, scales to zero) or "
                "(2) Hugging Face Spaces ZeroGPU (Gradio SDK, 48GB Blackwell, 5m/day free). "
                "Kaggle & Colab remain temporary experiment-only sessions (no permanent HTTPS endpoint)."
            )

    return {
        "selected_provider_id": selected["provider_id"],
        "selected_provider_name": selected["provider_name"],
        "persistent_https_endpoint": bool(selected.get("persistent_https_endpoint", False)),
        "deployment_status": "CONFIGURED" if selected.get("truth_status") == "CONFIGURED" else "OWNER_SETUP_REQUIRED",
        "budget_cap_inr": 0.0,
        "selection_reason": reason,
        "eligible_persistent_options": [m["provider_id"] for m in matrix if m.get("persistent_https_endpoint")],
        "temporary_experiment_only_options": [m["provider_id"] for m in matrix if not m.get("persistent_https_endpoint")],
    }
