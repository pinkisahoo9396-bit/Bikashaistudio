"""FastAPI ASGI Cloud AI Worker Server for BIKASH AI STUDIO – Tier 2 Open-Source Pipeline."""

from __future__ import annotations

import os
from pathlib import Path
from typing import Any, Dict, Optional

from tier2_worker import __version__
from tier2_worker.auth import WorkerAuthenticator
from tier2_worker.cloud_gpu_providers import CloudGpuProviderRegistry
from tier2_worker.gpu_detector import GpuAvailabilityDetector, ResourceMonitor
from tier2_worker.model_adapters import ModelManager
from tier2_worker.models import Tier2TaskType, ZeroCostBudgetPolicy
from tier2_worker.ott_streaming import (
    mint_playback_token,
    package_hls_dash,
    resolve_ott_media_type,
    sanitize_identifier,
    verify_playback_token,
)
from tier2_worker.queue_manager import FirestoreJobBridge, Tier2JobQueueManager

try:  # Expose request models at module scope so `from __future__ import annotations` resolves cleanly in FastAPI/Pydantic v2
    from pydantic import BaseModel, Field  # type: ignore

    class GenerationRequest(BaseModel):
        project_id: str = Field(default="default_project")
        user_id: str = Field(default="owner")
        model_id: str
        payload: Dict[str, Any] = Field(default_factory=dict)
        estimated_cost_inr: float = Field(default=0.0, ge=0.0)
        execute_now: bool = Field(default=True)

    class OttPackageRequest(BaseModel):
        content_id: str
        source_mp4_path: Optional[str] = None
        job_id: Optional[str] = None

    class OttTokenRequest(BaseModel):
        content_id: str
        user_id: str = Field(default="owner")
        ttl_seconds: int = Field(default=3600, ge=60, le=86400)

    _PYDANTIC_MODELS_AVAILABLE = True
except ImportError:  # pragma: no cover - allows stdlib-only unittest runs without pydantic
    _PYDANTIC_MODELS_AVAILABLE = False


class Tier2WorkerService:
    """Framework-agnostic service facade powering FastAPI routes and unit tests."""

    def __init__(
        self,
        state_dir: Optional[Path] = None,
        authenticator: Optional[WorkerAuthenticator] = None,
        gpu_detector: Optional[GpuAvailabilityDetector] = None,
        budget_policy: Optional[ZeroCostBudgetPolicy] = None,
        firestore_bridge: Optional[FirestoreJobBridge] = None,
    ) -> None:
        resolved_dir = state_dir or Path(os.environ.get("TIER2_STATE_DIR", "/tmp/bikash_tier2_worker"))
        self.auth = authenticator or WorkerAuthenticator()
        self.gpu_detector = gpu_detector or GpuAvailabilityDetector()
        self.resource_monitor = ResourceMonitor(resolved_dir / "artifacts")
        self.model_manager = ModelManager()
        self.provider_registry = CloudGpuProviderRegistry()
        self.queue = Tier2JobQueueManager(
            state_dir=resolved_dir,
            gpu_detector=self.gpu_detector,
            resource_monitor=self.resource_monitor,
            model_manager=self.model_manager,
            budget_policy=budget_policy or ZeroCostBudgetPolicy(budget_cap_inr=0.0, actual_spent_inr=0.0),
            firestore_bridge=firestore_bridge,
        )
        self.ott_output_root = (resolved_dir / "ott_streams").resolve()
        self.ott_output_root.mkdir(parents=True, exist_ok=True)

    def health_payload(self) -> Dict[str, Any]:
        gpu = self.gpu_detector.detect()
        resources = self.resource_monitor.snapshot()
        return {
            "service": "bikash-ai-studio-tier2-cloud-worker",
            "version": __version__,
            "status": "HEALTHY",
            "auth_configured": self.auth.is_configured,
            "gpu": gpu.to_dict(),
            "resources": resources.to_dict(),
            "budget": self.queue.budget_policy.to_dict(),
            "queue_metrics": self.queue.metrics_summary(),
            "models": [m.to_dict() for m in self.model_manager.inspect_all(gpu)],
            "cloud_gpu_providers": [p.to_dict() for p in self.provider_registry.audit_all_providers(gpu)],
        }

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
        if execute_now:
            job = self.queue.process_job(job.job_id)
        return job.to_dict()

    def resolve_ott_source_mp4(
        self,
        source_mp4_path: Optional[str] = None,
        job_id: Optional[str] = None,
    ) -> Path:
        raw_path = source_mp4_path.strip() if source_mp4_path else ""
        if job_id and job_id.strip():
            job = self.queue.get_job(job_id.strip())
            if job is None or not job.output_file_path:
                raise FileNotFoundError(f"Job '{job_id}' output MP4 not found.")
            if not raw_path:
                raw_path = job.output_file_path
        if not raw_path:
            raise ValueError("Provide either source_mp4_path or job_id.")

        candidate = Path(raw_path).expanduser().resolve()
        allowed_roots = (
            self.queue.storage.base_dir.resolve(),
            self.ott_output_root.resolve(),
        )
        in_allowed_root = False
        for root in allowed_roots:
            try:
                candidate.relative_to(root)
                in_allowed_root = True
                break
            except ValueError:
                continue
        if not in_allowed_root:
            raise PermissionError("Source MP4 path must reside inside worker storage or OTT stream directories.")
        if not candidate.exists() or not candidate.is_file():
            raise FileNotFoundError(f"Source MP4 missing on worker host: {candidate}")
        return candidate

    def package_ott_hls_dash(
        self,
        content_id: str,
        source_mp4_path: Optional[str] = None,
        job_id: Optional[str] = None,
    ) -> Dict[str, Any]:
        resolved_src = self.resolve_ott_source_mp4(
            source_mp4_path=source_mp4_path,
            job_id=job_id,
        )
        return package_hls_dash(
            content_id=content_id,
            source_mp4_path=str(resolved_src),
            output_root=self.ott_output_root,
        )

    def mint_ott_playback_token(
        self,
        content_id: str,
        user_id: str,
        ttl_seconds: int = 3600,
    ) -> Dict[str, Any]:
        return mint_playback_token(
            content_id=content_id,
            user_id=user_id,
            ttl_seconds=ttl_seconds,
        )

    def resolve_ott_manifest_file(self, content_id: str, filename: str) -> Path:
        safe_id = sanitize_identifier(content_id)
        safe_name = sanitize_identifier(filename)
        candidate = (self.ott_output_root / safe_id / safe_name).resolve()
        candidate.relative_to(self.ott_output_root)
        return candidate


def create_app(service: Optional[Tier2WorkerService] = None):
    """Builds the FastAPI application when FastAPI is installed in the deployment environment."""
    from fastapi import Depends, FastAPI, Header, HTTPException, Query  # type: ignore
    from fastapi.responses import FileResponse  # type: ignore
    if not _PYDANTIC_MODELS_AVAILABLE:  # pragma: no cover
        raise ImportError("pydantic is required for FastAPI ASGI routes.")

    worker = service or Tier2WorkerService()
    app = FastAPI(
        title="BIKASH AI STUDIO — Tier 2 Open-Source Cloud AI Worker",
        version=__version__,
        description="Real free-first open-source FLUX.1-schnell, LTX-Video, Wan 2.1, Kokoro TTS & MuseTalk worker.",
    )

    def require_bearer(authorization: Optional[str] = Header(default=None)) -> str:
        decision = worker.auth.verify_authorization_header(authorization)
        if not decision.authenticated:
            raise HTTPException(status_code=401, detail=decision.reason)
        return decision.subject or "authorized_client"

    @app.get("/health")
    def health(probe_gpu: bool = False) -> Dict[str, Any]:
        if probe_gpu:
            try:
                return worker.health_payload(force_gpu_probe=True)  # type: ignore[call-arg]
            except TypeError:
                return worker.health_payload()
        return worker.health_payload()

    @app.get("/v1/providers")
    def providers(_: str = Depends(require_bearer)) -> Dict[str, Any]:
        gpu = worker.gpu_detector.detect()
        return {"providers": [p.to_dict() for p in worker.provider_registry.audit_all_providers(gpu)]}

    @app.get("/v1/models")
    def models(_: str = Depends(require_bearer)) -> Dict[str, Any]:
        gpu = worker.gpu_detector.detect()
        return {"models": [m.to_dict() for m in worker.model_manager.inspect_all(gpu)]}

    @app.get("/v1/jobs")
    def list_jobs(_: str = Depends(require_bearer)) -> Dict[str, Any]:
        return {
            "metrics": worker.queue.metrics_summary(),
            "jobs": [j.to_dict() for j in worker.queue.list_jobs()],
        }

    @app.get("/v1/jobs/{job_id}")
    def get_job(job_id: str, _: str = Depends(require_bearer)) -> Dict[str, Any]:
        job = worker.queue.get_job(job_id)
        if job is None:
            raise HTTPException(status_code=404, detail="Job not found.")
        return job.to_dict()

    @app.post("/v1/jobs/{job_id}/retry")
    def retry_job(job_id: str, _: str = Depends(require_bearer)) -> Dict[str, Any]:
        try:
            return worker.queue.retry_job(job_id).to_dict()
        except KeyError as exc:
            raise HTTPException(status_code=404, detail=str(exc)) from exc

    @app.post("/v1/jobs/{job_id}/pause")
    def pause_job(job_id: str, _: str = Depends(require_bearer)) -> Dict[str, Any]:
        try:
            return worker.queue.pause_job(job_id).to_dict()
        except KeyError as exc:
            raise HTTPException(status_code=404, detail=str(exc)) from exc

    @app.get("/v1/jobs/{job_id}/result")
    def download_result(job_id: str, _: str = Depends(require_bearer)):
        job = worker.queue.get_job(job_id)
        if job is None or not job.output_file_path:
            raise HTTPException(status_code=404, detail="Job result unavailable.")
        result_path = Path(job.output_file_path).resolve()
        try:
            result_path.relative_to(worker.queue.storage.base_dir)
        except ValueError as exc:
            raise HTTPException(status_code=403, detail="Artifact path rejected.") from exc
        if not result_path.exists():
            raise HTTPException(status_code=404, detail="Artifact missing on disk.")
        return FileResponse(path=str(result_path), media_type=job.output_mime_type or "application/octet-stream")

    def _handle_generate(task_type: Tier2TaskType, req: GenerationRequest) -> Dict[str, Any]:
        try:
            return worker.submit_and_run(
                task_type=task_type,
                model_id=req.model_id,
                payload=req.payload,
                project_id=req.project_id,
                user_id=req.user_id,
                estimated_cost_inr=req.estimated_cost_inr,
                execute_now=req.execute_now,
            )
        except PermissionError as exc:
            raise HTTPException(status_code=402, detail=str(exc)) from exc
        except (ValueError, RuntimeError) as exc:
            raise HTTPException(status_code=400, detail=str(exc)) from exc

    @app.post("/v1/generate/image")
    def generate_image(req: GenerationRequest, _: str = Depends(require_bearer)) -> Dict[str, Any]:
        return _handle_generate(Tier2TaskType.IMAGE, req)

    @app.post("/v1/generate/video")
    def generate_video(req: GenerationRequest, _: str = Depends(require_bearer)) -> Dict[str, Any]:
        return _handle_generate(Tier2TaskType.VIDEO, req)

    @app.post("/v1/generate/voice")
    def generate_voice(req: GenerationRequest, _: str = Depends(require_bearer)) -> Dict[str, Any]:
        return _handle_generate(Tier2TaskType.VOICE, req)

    @app.post("/v1/generate/lipsync")
    def generate_lipsync(req: GenerationRequest, _: str = Depends(require_bearer)) -> Dict[str, Any]:
        return _handle_generate(Tier2TaskType.LIP_SYNC, req)

    @app.post("/v1/ott/package-hls")
    def ott_package_hls(req: OttPackageRequest, _: str = Depends(require_bearer)) -> Dict[str, Any]:
        try:
            return worker.package_ott_hls_dash(
                content_id=req.content_id,
                source_mp4_path=req.source_mp4_path,
                job_id=req.job_id,
            )
        except PermissionError as exc:
            raise HTTPException(status_code=403, detail=str(exc)) from exc
        except FileNotFoundError as exc:
            raise HTTPException(status_code=404, detail=str(exc)) from exc
        except ValueError as exc:
            raise HTTPException(status_code=400, detail=str(exc)) from exc

    @app.post("/v1/ott/playback-token")
    def ott_playback_token(req: OttTokenRequest, _: str = Depends(require_bearer)) -> Dict[str, Any]:
        try:
            return worker.mint_ott_playback_token(req.content_id, req.user_id, req.ttl_seconds)
        except ValueError as exc:
            raise HTTPException(status_code=400, detail=str(exc)) from exc

    @app.get("/v1/ott/manifests/{content_id}/{filename}")
    def ott_manifest_file(
        content_id: str,
        filename: str,
        authorization: Optional[str] = Header(default=None),
        token: Optional[str] = Query(default=None),
    ):
        bearer_ok = worker.auth.verify_authorization_header(authorization).authenticated
        signed_ok = bool(token and verify_playback_token(token, content_id))
        if not bearer_ok and not signed_ok:
            raise HTTPException(status_code=401, detail="Valid Bearer token or signed OTT playback token required.")
        try:
            manifest_path = worker.resolve_ott_manifest_file(content_id, filename)
        except ValueError as exc:
            raise HTTPException(status_code=403, detail=str(exc)) from exc
        if not manifest_path.exists():
            raise HTTPException(status_code=404, detail="OTT manifest not found.")
        return FileResponse(path=str(manifest_path), media_type=resolve_ott_media_type(filename))

    return app


try:  # Expose `app` for `uvicorn app:app` when FastAPI is installed
    app = create_app()
except ImportError:  # pragma: no cover - allows stdlib-only unittest runs
    app = None
