"""Tier 2.1 Pre-Flight Startup, GPU Capability, Auth, Storage & Crash Recovery Verification Script."""

from __future__ import annotations

import json
import sys
from pathlib import Path
from typing import Any, Dict

ROOT = Path(__file__).resolve().parents[1]
if str(ROOT) not in sys.path:
    sys.path.insert(0, str(ROOT))

from app import Tier2WorkerService  # noqa: E402
from tier2_worker.models import Tier2TruthStatus  # noqa: E402


def run_preflight_audit(state_dir: Path | None = None) -> Dict[str, Any]:
    service = Tier2WorkerService(state_dir=state_dir)
    health = service.health_payload()
    gpu = health["gpu"]
    resources = health["resources"]
    auth_ok = bool(health["auth_configured"])
    disk_ok = resources["disk_free_mb"] >= 512

    deployment_status = (
        "DEPLOYED"
        if (auth_ok and gpu["gpu_available"] and disk_ok)
        else (
            "DEPLOYMENT READY"
            if disk_ok
            else Tier2TruthStatus.BLOCKED.value
        )
    )

    blockers = []
    if not auth_ok:
        blockers.append("OWNER_SETUP_REQUIRED: Set TIER2_WORKER_AUTH_TOKENS (>=16 chars) via server secret manager.")
    if not gpu["gpu_available"]:
        blockers.append("GPU_UNAVAILABLE: No CUDA GPU detected on current host (deploy to HF ZeroGPU, Modal L4, or self-hosted NVIDIA GPU).")
    if not disk_ok:
        blockers.append("BLOCKED: Less than 512MB free disk space on worker host.")

    models_readiness = [
        {
            "adapter_id": m["adapter_id"],
            "model_name": m["model_name"],
            "task_type": m["task_type"],
            "license": m["license_name"],
            "min_vram_mb": m["min_vram_mb"],
            "runtime_ready": m["runtime_ready"],
            "truth_status": m["truth_status"],
            "detail": m["detail_message"],
        }
        for m in health.get("models", [])
    ]

    import os
    import shutil

    raw_port = os.environ.get("PORT", "7860").strip()
    resolved_port = int(raw_port) if raw_port.isdigit() else 7860
    deployment_diagnostics = {
        "port": resolved_port,
        "auth_configured": auth_ok,
        "hf_token_configured": bool(os.environ.get("HF_TOKEN", "").strip()),
        "ffmpeg_available": bool(shutil.which("ffmpeg")),
        "vram_free_mb": gpu["vram_free_mb"],
        "vram_thresholds_mb": {m["adapter_id"]: m["min_vram_mb"] for m in models_readiness},
        "vram_satisfied_models": [
            m["adapter_id"] for m in models_readiness if gpu["gpu_available"] and gpu["vram_free_mb"] >= m["min_vram_mb"]
        ],
    }

    return {
        "deployment_status": deployment_status,
        "auth_configured": auth_ok,
        "gpu_available": gpu["gpu_available"],
        "gpu_name": gpu["gpu_name"],
        "vram_free_mb": gpu["vram_free_mb"],
        "disk_free_mb": resources["disk_free_mb"],
        "budget_cap_inr": health["budget"]["budget_cap_inr"],
        "actual_spent_inr": health["budget"]["actual_spent_inr"],
        "deployment_diagnostics": deployment_diagnostics,
        "models_readiness": models_readiness,
        "discovery_matrix": service.provider_registry.discovery_matrix(service.gpu_detector.detect()),
        "blockers": blockers,
    }


if __name__ == "__main__":  # pragma: no cover
    print(json.dumps(run_preflight_audit(), indent=2))
