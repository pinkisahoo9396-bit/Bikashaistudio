"""Persistent Job Queue, Retry Manager, Result Storage Adapter, Crash Recovery & Firestore Bridge."""

from __future__ import annotations

import hashlib
import json
import os
import threading
import uuid
from datetime import datetime, timedelta, timezone
from pathlib import Path
from typing import Any, Callable, Dict, List, Optional

from .gpu_detector import GpuAvailabilityDetector, ResourceMonitor
from .model_adapters import AdapterExecutionResult, ModelManager
from .models import (
    Tier2JobStatus,
    Tier2TaskType,
    WorkerJob,
    ZeroCostBudgetPolicy,
    utc_now_iso,
)


_MODEL_PROVENANCE_CATALOG: Dict[str, tuple[str, str, str]] = {
    "flux_1_schnell": ("black-forest-labs/FLUX.1-schnell", "main", "Apache-2.0"),
    "ltx_video": ("Lightricks/LTX-Video", "main", "LTXV Open Weights License"),
    "wan_2_1_1_3b": ("Wan-AI/Wan2.1-T2V-1.3B-Diffusers", "main", "Apache-2.0"),
    "kokoro_tts": ("hexgrad/Kokoro-82M", "main", "Apache-2.0"),
    "musetalk_lipsync": ("TMElyralab/MuseTalk", "main", "MIT"),
}


def _build_job_provenance(
    job: WorkerJob,
    result: AdapterExecutionResult,
    gpu: Any,
    timestamp_utc: str,
) -> Dict[str, Any]:
    hf_repo, default_rev, lic = _MODEL_PROVENANCE_CATALOG.get(
        job.model_id.lower(), (job.model_id, "unknown", "unknown")
    )
    prompt_text = str(
        job.payload.get("prompt")
        or job.payload.get("text")
        or job.payload.get("dialogue_text")
        or ""
    ).strip()
    prompt_hash = hashlib.sha256(prompt_text.encode("utf-8")).hexdigest() if prompt_text else None
    is_zerogpu = os.environ.get("SPACES_ZERO_GPU", "").strip().lower() in {"1", "true", "yes"}
    if is_zerogpu and gpu.gpu_available:
        provider = "huggingface_spaces_zerogpu"
    elif gpu.gpu_available:
        provider = "self_hosted_cuda"
    else:
        provider = "unavailable_no_gpu"
    return {
        "model_id": job.model_id,
        "hf_repo": hf_repo,
        "model_revision": str(job.payload.get("model_revision") or default_rev),
        "model_license": lic,
        "inference_provider": provider,
        "job_id": job.job_id,
        "timestamp_utc": timestamp_utc,
        "gpu_info": {
            "gpu_available": bool(gpu.gpu_available),
            "gpu_name": str(gpu.gpu_name),
            "vram_total_mb": int(gpu.vram_total_mb),
            "vram_free_mb": int(gpu.vram_free_mb),
            "cuda_available": bool(gpu.cuda_available),
        },
        "input_prompt_hash": prompt_hash,
        "output_sha256": result.sha256,
        "generation_status": result.status.value,
        "error_message": result.error_message,
        "cost_inr": float(job.actual_cost_inr),
    }


class ResultStorageAdapter:
    """Confines generated media results inside a dedicated storage directory (blocks path traversal)."""

    def __init__(self, base_dir: Path) -> None:
        self._base_dir = base_dir.resolve()
        self._base_dir.mkdir(parents=True, exist_ok=True)

    @property
    def base_dir(self) -> Path:
        return self._base_dir

    def resolve_safe_path(self, filename: str) -> Path:
        candidate = (self._base_dir / filename).resolve()
        try:
            candidate.relative_to(self._base_dir)
        except ValueError as exc:
            raise ValueError(f"Path traversal blocked for '{filename}'.") from exc
        return candidate

    def job_output_dir(self, job_id: str) -> Path:
        safe_id = "".join(ch for ch in job_id if ch.isalnum() or ch in ("-", "_"))
        if not safe_id:
            raise ValueError("Invalid job_id for storage path.")
        path = self.resolve_safe_path(safe_id)
        path.mkdir(parents=True, exist_ok=True)
        return path


class FirestoreJobBridge:
    """Optional server-side Firestore job status mirror (uses custom database ID when configured)."""

    def __init__(
        self,
        project_id: Optional[str] = None,
        database_id: Optional[str] = None,
        publisher: Optional[Callable[[str, Dict[str, Any]], bool]] = None,
    ) -> None:
        self.project_id = project_id or os.environ.get("FIREBASE_PROJECT_ID", "").strip()
        self.database_id = database_id or os.environ.get(
            "FIRESTORE_DATABASE_ID",
            "ai-studio-android-bikashai-6062c703-d56a-4c1c-854d-b3915fea174a",
        )
        self._publisher = publisher
        self.synced_events: List[Dict[str, Any]] = []

    def document_path_for(self, job: WorkerJob) -> str:
        return f"users/{job.user_id}/projects/{job.project_id}/generation_jobs/{job.job_id}"

    def firestore_rest_url_for(self, job: WorkerJob) -> str:
        project = self.project_id or "gen-lang-client-0423243904"
        return (
            f"https://firestore.googleapis.com/v1/projects/{project}"
            f"/databases/{self.database_id}/documents/{self.document_path_for(job)}"
        )

    def to_firestore_fields(self, job: WorkerJob) -> Dict[str, Any]:
        progress_map = {
            Tier2JobStatus.PENDING.value: 5,
            Tier2JobStatus.QUEUED.value: 15,
            Tier2JobStatus.RUNNING.value: 55,
            Tier2JobStatus.RETRYING.value: 35,
            Tier2JobStatus.PAUSED.value: 25,
            Tier2JobStatus.COMPLETED.value: 100,
            Tier2JobStatus.FAILED.value: 0,
            Tier2JobStatus.GPU_UNAVAILABLE.value: 0,
        }
        return {
            "fields": {
                "jobId": {"stringValue": job.jobId if hasattr(job, "jobId") else job.job_id},
                "tier": {"stringValue": "TIER_2_CLOUD_GPU"},
                "taskType": {"stringValue": job.task_type},
                "modelId": {"stringValue": job.model_id},
                "status": {"stringValue": job.status},
                "progressPercent": {"integerValue": str(progress_map.get(job.status, 0))},
                "attempts": {"integerValue": str(job.attempts)},
                "outputMimeType": {"stringValue": job.output_mime_type or ""},
                "outputSizeBytes": {"integerValue": str(job.output_size_bytes)},
                "outputSha256": {"stringValue": job.output_sha256 or ""},
                "actualCostInr": {"doubleValue": float(job.actual_cost_inr)},
                "errorMessage": {"stringValue": job.error_message or ""},
                "updatedAtUtc": {"stringValue": job.updated_at_utc},
            }
        }

    def sync_job(self, job: WorkerJob) -> bool:
        doc_path = self.document_path_for(job)
        record = {
            "documentPath": doc_path,
            "firestoreRestUrl": self.firestore_rest_url_for(job),
            "databaseId": self.database_id,
            "tier": "TIER_2_CLOUD_GPU",
            "jobId": job.job_id,
            "status": job.status,
            "taskType": job.task_type,
            "modelId": job.model_id,
            "attempts": job.attempts,
            "outputSha256": job.output_sha256,
            "actualCostInr": job.actual_cost_inr,
            "updatedAtUtc": job.updated_at_utc,
        }
        self.synced_events.append(record)
        if self._publisher is not None:
            return bool(self._publisher(doc_path, record))
        return False


class Tier2JobQueueManager:
    """Thread-safe persistent job queue with ₹0 budget gate, exponential retry, pause, and crash recovery."""

    def __init__(
        self,
        state_dir: Path,
        gpu_detector: GpuAvailabilityDetector,
        resource_monitor: ResourceMonitor,
        model_manager: ModelManager,
        budget_policy: Optional[ZeroCostBudgetPolicy] = None,
        firestore_bridge: Optional[FirestoreJobBridge] = None,
    ) -> None:
        self._state_dir = state_dir.resolve()
        self._state_dir.mkdir(parents=True, exist_ok=True)
        self._store_file = self._state_dir / "tier2_jobs_queue.json"
        self.storage = ResultStorageAdapter(self._state_dir / "artifacts")
        self._gpu_detector = gpu_detector
        self._resource_monitor = resource_monitor
        self._model_manager = model_manager
        self.budget_policy = budget_policy or ZeroCostBudgetPolicy(budget_cap_inr=0.0, actual_spent_inr=0.0)
        self.firestore_bridge = firestore_bridge or FirestoreJobBridge()
        self._lock = threading.RLock()
        self._jobs: Dict[str, WorkerJob] = {}
        self._load_and_recover()

    def _load_and_recover(self) -> None:
        if not self._store_file.exists():
            return
        try:
            raw = json.loads(self._store_file.read_text(encoding="utf-8"))
            recovered = 0
            for item in raw.get("jobs", []):
                job = WorkerJob.from_dict(item)
                # Automatic crash recovery: orphaned RUNNING jobs move safely to RETRYING
                if job.status == Tier2JobStatus.RUNNING.value:
                    job.status = Tier2JobStatus.RETRYING.value
                    job.error_message = "Recovered orphaned RUNNING job after worker restart."
                    job.updated_at_utc = utc_now_iso()
                    recovered += 1
                self._jobs[job.job_id] = job
            if recovered > 0:
                self._persist_locked()
        except Exception:
            self._jobs = {}

    def _persist_locked(self) -> None:
        tmp = self._store_file.with_suffix(".tmp")
        payload = {
            "version": 1,
            "updated_at_utc": utc_now_iso(),
            "jobs": [job.to_dict() for job in self._jobs.values()],
        }
        tmp.write_text(json.dumps(payload, indent=2), encoding="utf-8")
        os.replace(tmp, self._store_file)

    def enqueue_job(
        self,
        task_type: str,
        model_id: str,
        payload: Dict[str, Any],
        project_id: str = "default_project",
        user_id: str = "owner",
        estimated_cost_inr: float = 0.0,
        max_attempts: int = 3,
    ) -> WorkerJob:
        normalized_task = task_type.upper()
        if normalized_task not in {t.value for t in Tier2TaskType}:
            raise ValueError(f"Unsupported task_type: {task_type}")

        if not self.budget_policy.allows_cost(estimated_cost_inr):
            raise PermissionError(
                f"ZERO_COST_CAP_BLOCKED: Estimated cost ₹{estimated_cost_inr:.2f} exceeds ₹{self.budget_policy.budget_cap_inr:.2f} budget cap without Owner approval."
            )

        resources = self._resource_monitor.snapshot()
        if not resources.has_sufficient_disk():
            raise RuntimeError(
                f"STORAGE_FULL: Free disk {resources.disk_free_mb}MB or artifact storage {resources.storage_dir_used_mb}MB/{resources.storage_limit_mb}MB exceeded."
            )

        job_id = f"t2_{normalized_task.lower()}_{uuid.uuid4().hex[:12]}"
        job = WorkerJob(
            job_id=job_id,
            project_id=project_id,
            user_id=user_id,
            task_type=normalized_task,
            model_id=model_id,
            status=Tier2JobStatus.QUEUED.value,
            payload={**payload, "job_id": job_id, "model_id": model_id},
            max_attempts=max(1, min(max_attempts, 5)),
            estimated_cost_inr=estimated_cost_inr,
            actual_cost_inr=0.0,
        )
        with self._lock:
            self._jobs[job.job_id] = job
            self._persist_locked()
        self.firestore_bridge.sync_job(job)
        return job

    def process_job(self, job_id: str) -> WorkerJob:
        with self._lock:
            job = self._jobs.get(job_id)
            if job is None:
                raise KeyError(f"Job '{job_id}' not found.")
            if job.status == Tier2JobStatus.PAUSED.value:
                return job
            job.status = Tier2JobStatus.RUNNING.value
            job.attempts += 1
            job.updated_at_utc = utc_now_iso()
            self._persist_locked()

        self.firestore_bridge.sync_job(job)
        gpu = self._gpu_detector.detect()
        adapter = self._model_manager.get_adapter(job.task_type)
        if adapter is None:
            result = AdapterExecutionResult(status=Tier2JobStatus.FAILED, error_message=f"No adapter for {job.task_type}.")
        else:
            out_dir = self.storage.job_output_dir(job.job_id)
            result = adapter.execute(job.payload, out_dir, gpu)

        timestamp_utc = utc_now_iso()
        provenance_record = _build_job_provenance(
            job=job,
            result=result,
            gpu=gpu,
            timestamp_utc=timestamp_utc,
        )
        if result.status == Tier2JobStatus.COMPLETED and result.output_path is not None:
            try:
                sidecar = out_dir / "provenance.json"
                sidecar.write_text(json.dumps(provenance_record, indent=2), encoding="utf-8")
            except Exception:
                pass

        with self._lock:
            job.status = result.status.value
            job.output_file_path = str(result.output_path) if result.output_path else None
            job.output_mime_type = result.mime_type
            job.output_size_bytes = result.size_bytes
            job.output_sha256 = result.sha256
            job.validation_summary = result.validation_summary
            job.fallback_recommendation = result.fallback_recommendation
            job.error_message = result.error_message
            job.updated_at_utc = timestamp_utc
            job.provenance = provenance_record

            if result.status == Tier2JobStatus.FAILED and job.attempts < job.max_attempts:
                backoff_sec = 2 ** job.attempts
                job.status = Tier2JobStatus.RETRYING.value
                job.next_retry_after_utc = (datetime.now(timezone.utc) + timedelta(seconds=backoff_sec)).isoformat()
            self._persist_locked()

        self.firestore_bridge.sync_job(job)
        return job

    def pause_job(self, job_id: str) -> WorkerJob:
        with self._lock:
            job = self._jobs.get(job_id)
            if job is None:
                raise KeyError(f"Job '{job_id}' not found.")
            job.status = Tier2JobStatus.PAUSED.value
            job.updated_at_utc = utc_now_iso()
            self._persist_locked()
        self.firestore_bridge.sync_job(job)
        return job

    def retry_job(self, job_id: str) -> WorkerJob:
        with self._lock:
            job = self._jobs.get(job_id)
            if job is None:
                raise KeyError(f"Job '{job_id}' not found.")
            if job.attempts >= job.max_attempts:
                job.attempts = 0
            job.status = Tier2JobStatus.QUEUED.value
            job.error_message = None
            job.next_retry_after_utc = None
            job.updated_at_utc = utc_now_iso()
            self._persist_locked()
        self.firestore_bridge.sync_job(job)
        return self.process_job(job_id)

    def get_job(self, job_id: str) -> Optional[WorkerJob]:
        with self._lock:
            return self._jobs.get(job_id)

    def list_jobs(self) -> List[WorkerJob]:
        with self._lock:
            return sorted(self._jobs.values(), key=lambda j: j.created_at_utc, reverse=True)

    def metrics_summary(self) -> Dict[str, Any]:
        jobs = self.list_jobs()
        counts = {status.value: 0 for status in Tier2JobStatus}
        for job in jobs:
            counts[job.status] = counts.get(job.status, 0) + 1
        return {
            "total_jobs": len(jobs),
            "queue_length": counts[Tier2JobStatus.PENDING.value]
            + counts[Tier2JobStatus.QUEUED.value]
            + counts[Tier2JobStatus.RETRYING.value],
            "running_jobs": counts[Tier2JobStatus.RUNNING.value],
            "completed_jobs": counts[Tier2JobStatus.COMPLETED.value],
            "failed_jobs": counts[Tier2JobStatus.FAILED.value],
            "gpu_unavailable_jobs": counts[Tier2JobStatus.GPU_UNAVAILABLE.value],
            "paused_jobs": counts[Tier2JobStatus.PAUSED.value],
            "status_breakdown": counts,
        }
