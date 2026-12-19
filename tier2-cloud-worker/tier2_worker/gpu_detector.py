"""Honest GPU Availability Detector and Host Resource Monitor (never fabricates GPU presence)."""

from __future__ import annotations

import os
import shutil
import subprocess
from pathlib import Path
from typing import Callable, Optional, Tuple

from .models import GpuHardwareInfo, ResourceUsageSnapshot


def _default_nvidia_smi_runner() -> Tuple[int, str]:
    binary = shutil.which("nvidia-smi")
    if not binary:
        return 127, "nvidia-smi not found on host"
    try:
        completed = subprocess.run(
            [
                binary,
                "--query-gpu=name,memory.total,memory.free",
                "--format=csv,noheader,nounits",
            ],
            capture_output=True,
            text=True,
            timeout=5,
            check=False,
        )
        return completed.returncode, (completed.stdout or completed.stderr or "").strip()
    except Exception as exc:  # pragma: no cover - defensive runtime guard
        return 1, str(exc)


class GpuAvailabilityDetector:
    """Detects real NVIDIA/CUDA GPU availability without ever faking hardware."""

    def __init__(
        self,
        nvidia_smi_runner: Optional[Callable[[], Tuple[int, str]]] = None,
    ) -> None:
        self._nvidia_smi_runner = nvidia_smi_runner or _default_nvidia_smi_runner

    def detect(self) -> GpuHardwareInfo:
        code, output = self._nvidia_smi_runner()
        if code == 0 and output:
            first_line = output.splitlines()[0].strip()
            parts = [p.strip() for p in first_line.split(",")]
            if len(parts) >= 3:
                try:
                    name = parts[0]
                    total_mb = int(float(parts[1]))
                    free_mb = int(float(parts[2]))
                    if total_mb > 0:
                        return GpuHardwareInfo(
                            gpu_available=True,
                            gpu_name=name,
                            vram_total_mb=total_mb,
                            vram_free_mb=free_mb,
                            cuda_available=True,
                            detection_source="nvidia-smi",
                            detail_message=f"Verified CUDA GPU: {name} ({free_mb}MB free / {total_mb}MB total).",
                        )
                except ValueError:
                    pass

        # Fallback: optional torch.cuda check if PyTorch with CUDA is installed
        try:
            import torch  # type: ignore

            if torch.cuda.is_available() and torch.cuda.device_count() > 0:
                props = torch.cuda.get_device_properties(0)
                total_mb = int(props.total_memory // (1024 * 1024))
                free_bytes, _ = torch.cuda.mem_get_info(0)
                free_mb = int(free_bytes // (1024 * 1024))
                return GpuHardwareInfo(
                    gpu_available=True,
                    gpu_name=str(props.name),
                    vram_total_mb=total_mb,
                    vram_free_mb=free_mb,
                    cuda_available=True,
                    detection_source="torch.cuda",
                    detail_message=f"Verified PyTorch CUDA GPU: {props.name} ({free_mb}MB free / {total_mb}MB total).",
                )
        except Exception:
            pass

        return GpuHardwareInfo(
            gpu_available=False,
            gpu_name="NONE",
            vram_total_mb=0,
            vram_free_mb=0,
            cuda_available=False,
            detection_source="host_probe",
            detail_message="GPU_UNAVAILABLE: No NVIDIA/CUDA GPU detected on this host. Jobs requiring GPU will queue safely or use Tier 1 local fallback.",
        )


class ResourceMonitor:
    """Inspects host CPU, RAM, disk space, and Tier 2 artifact storage budget."""

    def __init__(self, storage_dir: Path, storage_limit_mb: int = 4096) -> None:
        self._storage_dir = storage_dir
        self._storage_limit_mb = max(256, storage_limit_mb)

    def _read_linux_meminfo_mb(self) -> Tuple[int, int]:
        meminfo = Path("/proc/meminfo")
        if not meminfo.exists():
            return 0, 0
        total_kb = 0
        avail_kb = 0
        try:
            for line in meminfo.read_text(encoding="utf-8").splitlines():
                if line.startswith("MemTotal:"):
                    total_kb = int(line.split()[1])
                elif line.startswith("MemAvailable:"):
                    avail_kb = int(line.split()[1])
        except Exception:
            return 0, 0
        return total_kb // 1024, avail_kb // 1024

    def _compute_dir_size_mb(self) -> float:
        if not self._storage_dir.exists():
            return 0.0
        total_bytes = 0
        for root, _, files in os.walk(self._storage_dir):
            for fname in files:
                try:
                    total_bytes += (Path(root) / fname).stat().st_size
                except OSError:
                    pass
        return round(total_bytes / (1024.0 * 1024.0), 2)

    def snapshot(self) -> ResourceUsageSnapshot:
        self._storage_dir.mkdir(parents=True, exist_ok=True)
        cpu_count = os.cpu_count() or 1
        try:
            load_1m = round(os.getloadavg()[0], 2)
        except (AttributeError, OSError):
            load_1m = 0.0

        ram_total_mb, ram_avail_mb = self._read_linux_meminfo_mb()
        disk = shutil.disk_usage(self._storage_dir)
        disk_total_mb = int(disk.total // (1024 * 1024))
        disk_free_mb = int(disk.free // (1024 * 1024))
        used_mb = self._compute_dir_size_mb()

        return ResourceUsageSnapshot(
            cpu_count=cpu_count,
            load_avg_1m=load_1m,
            ram_total_mb=ram_total_mb,
            ram_available_mb=ram_avail_mb,
            disk_total_mb=disk_total_mb,
            disk_free_mb=disk_free_mb,
            storage_dir_used_mb=used_mb,
            storage_limit_mb=self._storage_limit_mb,
        )
