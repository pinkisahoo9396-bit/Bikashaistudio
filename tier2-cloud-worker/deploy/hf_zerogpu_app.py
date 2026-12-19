"""Hugging Face Spaces ZeroGPU (Gradio SDK) Bridge mounting the existing Tier 2 FastAPI Worker.

WHY THIS EXISTS (Verified HF ZeroGPU Policy):
- Free Hugging Face ZeroGPU (NVIDIA H200 / A10G dynamic GPU slices, 5 min/day free quota, ₹0.00)
  is ONLY available on Spaces configured with `sdk: gradio` (NOT `sdk: docker`).
- On ZeroGPU Spaces, CUDA devices are ONLY allocated inside functions decorated with `@spaces.GPU`.
- This bridge subclasses `Tier2WorkerService` so GPU inference tasks (`IMAGE`, `VIDEO`, `LIP_SYNC`)
  execute inside a `@spaces.GPU(duration=120)` wrapper while keeping Bearer auth strictly in Space Secrets.
"""

from __future__ import annotations

import importlib.util
import os
import shutil
import sys
import time
from pathlib import Path
from typing import Any, Dict, List, Optional

# Hugging Face Spaces overlayfs only guarantees writable storage under /tmp
os.environ.setdefault("HF_HOME", "/tmp/hf_cache")
os.environ.setdefault("HUGGINGFACE_HUB_CACHE", "/tmp/hf_cache/hub")
os.environ.setdefault("TORCH_HOME", "/tmp/torch_cache")
os.environ.setdefault("TIER2_STATE_DIR", "/tmp/bikash_tier2_worker")

try:  # HF ZeroGPU requires `spaces` to be imported before any module touches CUDA/torch
    import spaces as _hf_spaces  # type: ignore
except ImportError:
    _hf_spaces = None

ROOT = Path(__file__).resolve().parents[1]
if str(ROOT) not in sys.path:
    sys.path.insert(0, str(ROOT))

from app import Tier2WorkerService, create_app  # noqa: E402
from tier2_worker.models import Tier2TaskType  # noqa: E402


def _is_hf_zerogpu_runtime() -> bool:
    """Returns True ONLY when executing inside a genuine Hugging Face Spaces ZeroGPU runtime."""
    zero_gpu_flag = os.environ.get("SPACES_ZERO_GPU", "").strip().lower()
    if zero_gpu_flag not in {"1", "true", "yes"}:
        return False
    try:
        import spaces  # type: ignore  # noqa: F401

        return True
    except ImportError:
        return False


def _resolve_gpu_decorator():
    try:
        import spaces  # type: ignore

        return spaces.GPU
    except ImportError:  # CPU-only fallback outside ZeroGPU runtime

        def _noop_decorator(fn=None, **_kwargs):
            return fn if fn is not None else (lambda f: f)

        return _noop_decorator


def _is_dir_writable(path_str: str) -> bool:
    try:
        p = Path(path_str)
        p.mkdir(parents=True, exist_ok=True)
        probe = p / ".write_probe"
        probe.write_text("ok", encoding="utf-8")
        probe.unlink(missing_ok=True)
        return True
    except Exception:
        return False


def _resolve_port() -> int:
    raw = os.environ.get("PORT", "7860").strip()
    try:
        val = int(raw)
        return val if 1 <= val <= 65535 else 7860
    except ValueError:
        return 7860


def _build_deployment_diagnostics(gpu_info: Dict[str, Any], auth_configured: bool) -> Dict[str, Any]:
    required_packages: List[str] = [
        "gradio",
        "spaces",
        "fastapi",
        "uvicorn",
        "torch",
        "torchvision",
        "diffusers",
        "transformers",
        "accelerate",
        "peft",
        "safetensors",
        "imageio",
        "kokoro",
        "soundfile",
    ]
    installed = {pkg: (importlib.util.find_spec(pkg) is not None) for pkg in required_packages}
    missing = [pkg for pkg, ok in installed.items() if not ok]
    gpu_available = bool(gpu_info.get("gpu_available", False))
    vram_free_mb = int(gpu_info.get("vram_free_mb", 0) or 0)
    ffmpeg_ok = bool(shutil.which("ffmpeg")) or (importlib.util.find_spec("imageio_ffmpeg") is not None)
    espeak_ok = bool(shutil.which("espeak-ng") or shutil.which("espeak"))

    vram_thresholds_mb = {
        "flux_1_schnell": 12000,
        "ltx_video": 12000,
        "wan_2_1_1_3b": 10000,
        "musetalk_lipsync": 8000,
        "kokoro_tts": 2048,
    }
    vram_eligibility = {
        model_id: (gpu_available and vram_free_mb >= min_vram)
        for model_id, min_vram in vram_thresholds_mb.items()
    }

    return {
        "sdk_mode": "gradio_zerogpu" if _is_hf_zerogpu_runtime() else "fastapi_standard",
        "port": _resolve_port(),
        "zerogpu_env_flag": os.environ.get("SPACES_ZERO_GPU", "").strip().lower() in {"1", "true", "yes"},
        "spaces_sdk_installed": installed["spaces"],
        "bearer_auth_configured": auth_configured,
        "tier2_worker_url_configured": bool(os.environ.get("TIER2_WORKER_URL", "").strip()),
        "hf_token_configured": bool(os.environ.get("HF_TOKEN", "").strip()),
        "hf_cache_writable": _is_dir_writable(os.environ.get("HF_HOME", "/tmp/hf_cache")),
        "state_dir_writable": _is_dir_writable(os.environ.get("TIER2_STATE_DIR", "/tmp/bikash_tier2_worker")),
        "ffmpeg_available": ffmpeg_ok,
        "espeak_ng_available": espeak_ok,
        "ott_streaming_ready": (importlib.util.find_spec("tier2_worker.ott_streaming") is not None),
        "installed_packages": installed,
        "missing_packages": missing,
        "vram_free_mb": vram_free_mb,
        "vram_eligibility": vram_eligibility,
    }


class ZeroGpuTier2WorkerService(Tier2WorkerService):
    """Tier2WorkerService subclass that acquires a ZeroGPU slice for real GPU inference & health probes."""

    HEALTH_CACHE_TTL_SECONDS = 300.0

    def __init__(self, *args, **kwargs) -> None:
        super().__init__(*args, **kwargs)
        self._cached_zerogpu_health: Optional[Dict[str, Any]] = None
        self._cached_zerogpu_health_at: float = 0.0
        gpu_decorator = _resolve_gpu_decorator()

        @gpu_decorator(duration=120)
        def _execute_on_zerogpu(job_id: str) -> Dict[str, Any]:
            return self.queue.process_job(job_id).to_dict()

        @gpu_decorator(duration=60)
        def _probe_health_on_zerogpu() -> Dict[str, Any]:
            return super(ZeroGpuTier2WorkerService, self).health_payload()

        self._execute_on_zerogpu = _execute_on_zerogpu
        self._probe_health_on_zerogpu = _probe_health_on_zerogpu

    def health_payload(self, force_gpu_probe: bool = False) -> Dict[str, Any]:
        """Returns genuine hardware health & secret-free deployment diagnostics.

        On Hugging Face ZeroGPU Spaces, CUDA devices are dynamically attached ONLY inside
        `@spaces.GPU` functions. Calling `_probe_health_on_zerogpu()` (with a 5-minute TTL cache
        to preserve free daily quota) acquires a real ZeroGPU slice and returns authentic CUDA
        hardware metrics. On non-ZeroGPU / CPU hosts, falls back strictly to `super().health_payload()`
        and NEVER fabricates GPU availability.
        """
        if not _is_hf_zerogpu_runtime():
            payload = super().health_payload()
            payload["zerogpu_runtime"] = False
            payload["deployment_diagnostics"] = _build_deployment_diagnostics(
                payload.get("gpu") or {},
                bool(payload.get("auth_configured", False)),
            )
            return payload

        now = time.monotonic()
        if (
            not force_gpu_probe
            and self._cached_zerogpu_health is not None
            and (now - self._cached_zerogpu_health_at) < self.HEALTH_CACHE_TTL_SECONDS
        ):
            cached = dict(self._cached_zerogpu_health)
            cached["zerogpu_health_cached"] = True
            return cached

        payload = self._probe_health_on_zerogpu()
        payload["zerogpu_runtime"] = True
        payload["zerogpu_health_cached"] = False
        payload["deployment_diagnostics"] = _build_deployment_diagnostics(
            payload.get("gpu") or {},
            bool(payload.get("auth_configured", False)),
        )
        self._cached_zerogpu_health = dict(payload)
        self._cached_zerogpu_health_at = now
        return payload

    def submit_and_run(
        self,
        task_type: Tier2TaskType,
        model_id: str,
        payload: Dict[str, Any],
        project_id: str = "default_project",
        user_id: str = "owner",
        estimated_cost_inr: float = 0.0,
        execute_now: bool = True,
    ) -> Dict[str, Any]:
        job = self.queue.enqueue_job(
            task_type=task_type.value,
            model_id=model_id,
            payload=payload,
            project_id=project_id,
            user_id=user_id,
            estimated_cost_inr=estimated_cost_inr,
        )
        if not execute_now:
            return job.to_dict()
        if task_type in {Tier2TaskType.IMAGE, Tier2TaskType.VIDEO, Tier2TaskType.LIP_SYNC}:
            return self._execute_on_zerogpu(job.job_id)
        return self.queue.process_job(job.job_id).to_dict()


def build_hf_zerogpu_application():
    """Mounts existing Tier 2 FastAPI app with ZeroGPU inference wrapping alongside a Gradio status UI."""
    import gradio as gr  # type: ignore
    from fastapi.responses import RedirectResponse  # type: ignore

    worker_service = ZeroGpuTier2WorkerService()
    fastapi_app = create_app(worker_service)

    @fastapi_app.get("/", include_in_schema=False)
    def root_redirect():
        """Ensures Hugging Face Spaces readiness probe on GET / succeeds cleanly."""
        return RedirectResponse(url="/ui", status_code=307)

    with gr.Blocks(title="BIKASH AI STUDIO — Tier 2 ZeroGPU Worker") as demo:
        gr.Markdown("## BIKASH AI STUDIO — Tier 2 Free-First Open-Source Cloud AI Worker (₹0.00 Cap)")
        gr.Markdown(
            "API routes `/health`, `/v1/jobs`, `/v1/generate/image`, `/v1/generate/video`, "
            "`/v1/generate/voice`, `/v1/generate/lipsync` are active via server-side Bearer authentication "
            "with `@spaces.GPU` dynamic GPU allocation."
        )
        gr.Markdown(
            "### Owner Setup Assistant (`TIER2_WORKER_URL` & `TIER2_WORKER_AUTH_TOKENS` — No Secrets Displayed)\n"
            "1. Space Settings → **Variables and Secrets**: add `TIER2_WORKER_AUTH_TOKENS` (>=32 random chars) and optional read-only `HF_TOKEN`.\n"
            "2. Copy your Space **Direct URL** (`https://<user>-<space>.hf.space`) into **BIKASH AI STUDIO → AI CEO → Tier 2 GPU Control Center** as `TIER2_WORKER_URL`.\n"
            "3. Run the acceptance probe locally: "
            "`TIER2_WORKER_URL=\"https://<user>-<space>.hf.space\" TIER2_WORKER_AUTH_TOKENS=\"<secret>\" "
            "python3 tier2-cloud-worker/deploy/live_gpu_acceptance_probe.py`"
        )
        btn = gr.Button("Inspect Live ZeroGPU Health")
        out = gr.JSON(label="Worker Health Snapshot")
        btn.click(fn=lambda: worker_service.health_payload(force_gpu_probe=True), outputs=out)

    demo.queue(default_concurrency_limit=2)
    return gr.mount_gradio_app(fastapi_app, demo, path="/ui")


if __name__ == "__main__":  # pragma: no cover
    import uvicorn  # type: ignore

    uvicorn.run(
        build_hf_zerogpu_application(),
        host="0.0.0.0",
        port=int(os.environ.get("PORT", "7860")),
    )
