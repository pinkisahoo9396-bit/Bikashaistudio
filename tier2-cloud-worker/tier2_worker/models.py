"""Core domain models, job lifecycle enums, and zero-cost guardrails for Tier 2 Cloud AI Worker."""

from __future__ import annotations

from dataclasses import asdict, dataclass, field
from datetime import datetime, timezone
from enum import Enum
from typing import Any, Dict, List, Optional


class Tier2JobStatus(str, Enum):
    PENDING = "PENDING"
    QUEUED = "QUEUED"
    RUNNING = "RUNNING"
    COMPLETED = "COMPLETED"
    FAILED = "FAILED"
    PAUSED = "PAUSED"
    RETRYING = "RETRYING"
    GPU_UNAVAILABLE = "GPU_UNAVAILABLE"


class Tier2TruthStatus(str, Enum):
    IMPLEMENTED = "IMPLEMENTED"
    CONFIGURED = "CONFIGURED"
    TESTED = "TESTED"
    LIVE_VERIFIED = "LIVE VERIFIED"
    SIMULATED = "SIMULATED"
    PENDING = "PENDING"
    BLOCKED = "BLOCKED"
    OWNER_SETUP_REQUIRED = "OWNER_SETUP_REQUIRED"


class Tier2TaskType(str, Enum):
    IMAGE = "IMAGE"
    VIDEO = "VIDEO"
    VOICE = "VOICE"
    LIP_SYNC = "LIP_SYNC"


def utc_now_iso() -> str:
    return datetime.now(timezone.utc).isoformat()


@dataclass
class ZeroCostBudgetPolicy:
    budget_cap_inr: float = 0.0
    actual_spent_inr: float = 0.0
    paid_gpu_enabled: bool = False
    owner_approval_token: Optional[str] = None

    def allows_cost(self, estimated_cost_inr: float) -> bool:
        if estimated_cost_inr <= 0.0:
            return True
        if not self.paid_gpu_enabled or not self.owner_approval_token:
            return False
        return (self.actual_spent_inr + estimated_cost_inr) <= self.budget_cap_inr

    def to_dict(self) -> Dict[str, Any]:
        return {
            "budget_cap_inr": self.budget_cap_inr,
            "actual_spent_inr": self.actual_spent_inr,
            "paid_gpu_enabled": self.paid_gpu_enabled,
            "zero_cost_enforced": self.budget_cap_inr <= 0.0 and not self.paid_gpu_enabled,
        }


@dataclass
class GpuHardwareInfo:
    gpu_available: bool
    gpu_name: str
    vram_total_mb: int
    vram_free_mb: int
    cuda_available: bool
    detection_source: str
    detail_message: str

    def to_dict(self) -> Dict[str, Any]:
        return asdict(self)


@dataclass
class ResourceUsageSnapshot:
    cpu_count: int
    load_avg_1m: float
    ram_total_mb: int
    ram_available_mb: int
    disk_total_mb: int
    disk_free_mb: int
    storage_dir_used_mb: float
    storage_limit_mb: int
    timestamp_utc: str = field(default_factory=utc_now_iso)

    def has_sufficient_disk(self, min_free_mb: int = 512) -> bool:
        return self.disk_free_mb >= min_free_mb and (self.storage_dir_used_mb < self.storage_limit_mb)

    def to_dict(self) -> Dict[str, Any]:
        return asdict(self)


@dataclass
class ModelAdapterStatus:
    adapter_id: str
    task_type: str
    model_name: str
    license_name: str
    min_vram_mb: int
    truth_status: str
    runtime_ready: bool
    weights_cached: bool
    detail_message: str
    supported_languages: List[str] = field(default_factory=list)
    fallback_note: Optional[str] = None

    def to_dict(self) -> Dict[str, Any]:
        return asdict(self)


@dataclass
class CloudGpuProviderAudit:
    provider_id: str
    provider_name: str
    free_tier_eligible: bool
    free_quota_summary: str
    runtime_limits: str
    gpu_hardware_tier: str
    gpu_currently_available: bool
    compatible_models: List[str]
    storage_limits: str
    auth_requirements: str
    license_and_tos_notes: str
    truth_status: str
    estimated_cost_inr: float = 0.0
    blocker_reason: Optional[str] = None

    def to_dict(self) -> Dict[str, Any]:
        return asdict(self)


@dataclass
class WorkerJob:
    job_id: str
    project_id: str
    user_id: str
    task_type: str
    model_id: str
    status: str = Tier2JobStatus.PENDING.value
    payload: Dict[str, Any] = field(default_factory=dict)
    attempts: int = 0
    max_attempts: int = 3
    next_retry_after_utc: Optional[str] = None
    output_file_path: Optional[str] = None
    output_mime_type: Optional[str] = None
    output_size_bytes: int = 0
    output_sha256: Optional[str] = None
    validation_summary: Optional[str] = None
    fallback_recommendation: Optional[str] = None
    error_message: Optional[str] = None
    estimated_cost_inr: float = 0.0
    actual_cost_inr: float = 0.0
    provider_id: str = "tier2_self_hosted_or_free_gpu"
    created_at_utc: str = field(default_factory=utc_now_iso)
    updated_at_utc: str = field(default_factory=utc_now_iso)
    provenance: Dict[str, Any] = field(default_factory=dict)

    def to_dict(self) -> Dict[str, Any]:
        return asdict(self)

    @classmethod
    def from_dict(cls, data: Dict[str, Any]) -> "WorkerJob":
        return cls(
            job_id=str(data["job_id"]),
            project_id=str(data.get("project_id", "default_project")),
            user_id=str(data.get("user_id", "owner")),
            task_type=str(data["task_type"]),
            model_id=str(data["model_id"]),
            status=str(data.get("status", Tier2JobStatus.PENDING.value)),
            payload=dict(data.get("payload") or {}),
            attempts=int(data.get("attempts", 0)),
            max_attempts=int(data.get("max_attempts", 3)),
            next_retry_after_utc=data.get("next_retry_after_utc"),
            output_file_path=data.get("output_file_path"),
            output_mime_type=data.get("output_mime_type"),
            output_size_bytes=int(data.get("output_size_bytes", 0)),
            output_sha256=data.get("output_sha256"),
            validation_summary=data.get("validation_summary"),
            fallback_recommendation=data.get("fallback_recommendation"),
            error_message=data.get("error_message"),
            estimated_cost_inr=float(data.get("estimated_cost_inr", 0.0)),
            actual_cost_inr=float(data.get("actual_cost_inr", 0.0)),
            provider_id=str(data.get("provider_id", "tier2_self_hosted_or_free_gpu")),
            created_at_utc=str(data.get("created_at_utc", utc_now_iso())),
            updated_at_utc=str(data.get("updated_at_utc", utc_now_iso())),
            provenance=dict(data.get("provenance") or {}),
        )
