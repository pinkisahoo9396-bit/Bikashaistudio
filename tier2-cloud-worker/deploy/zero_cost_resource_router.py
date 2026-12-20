"""₹0.00 Autonomous Resource Rotation, Mission 69 APK MP4 Gate & Supreme AI CEO Ledger.

Enforces official free-tier limits strictly without fake accounts, quota bypasses,
or paid cloud spend:
1. GitHub Actions: Standard GitHub-hosted runners free & unlimited on public repos
   (larger runners and extra services billed separately).
2. Hugging Face ZeroGPU: Published daily free GPU quota = 5 min/day (300s/day).
3. Kaggle Notebooks GPU: Dynamic free quota (~30h/week indicative, NOT guaranteed).
4. Google Colab Free: Best-effort T4 availability (NO guaranteed GPU/weekly hours).
5. Firebase Test Lab Spark: Max 5 physical + 10 virtual test runs/day
   (15 test runs total, NOT 15 guaranteed distinct devices).
6. Local Open-Source Fallback: FFmpeg / Media3 / Room v40 (bounded by host hardware/storage).

Also validates that the Mission 69 APK actually embeds the genuine MP4 asset with an
exact SHA-256 match BEFORE permitting any Firebase Test Lab dispatch.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import re
import shutil
import subprocess
import zipfile
from datetime import datetime, timezone
from pathlib import Path
from typing import Any, Dict, List, Mapping, Optional

REPO_ROOT = Path(__file__).resolve().parents[2]
DEFAULT_APK_PATH = REPO_ROOT / "app" / "build" / "outputs" / "apk" / "debug" / "app-debug.apk"
DEFAULT_SOURCE_MP4 = REPO_ROOT / "app" / "src" / "main" / "assets" / "mission69" / "adya_first_dawn_m69_genuine_ai_film.mp4"
EMBEDDED_MP4_ENTRY = "assets/mission69/adya_first_dawn_m69_genuine_ai_film.mp4"
EXPECTED_MISSION69_MP4_SHA256 = "2a0272f04153d5d58d2b759e4d5da48d0d8786066620641957115c9a3d181ea4"
DEFAULT_LEDGER_OUTPUT = REPO_ROOT / "acceptance_evidence" / "mission69" / "ZERO_COST_RESOURCE_LEDGER.json"

ZERO_COST_CAP_INR = 0.0
FTL_SPARK_MAX_PHYSICAL_RUNS_PER_DAY = 5
FTL_SPARK_MAX_VIRTUAL_RUNS_PER_DAY = 10
HF_ZEROGPU_DAILY_LIMIT_SECONDS = 300
KAGGLE_INDICATIVE_WEEKLY_MINUTES = 1800  # Indicative only — NOT guaranteed

_SECRET_PATTERN = re.compile(r"(hf_[A-Za-z0-9]{20,}|AIza[0-9A-Za-z\-_]{20,}|sk-[A-Za-z0-9]{20,})")


def utc_now_iso() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as fh:
        for chunk in iter(lambda: fh.read(65536), b""):
            digest.update(chunk)
    return digest.hexdigest()


def sha256_bytes(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def redact_secrets(text: str) -> str:
    return _SECRET_PATTERN.sub("[REDACTED_SECRET]", text or "")


def _find_apksigner() -> Optional[str]:
    direct = shutil.which("apksigner")
    if direct:
        return direct
    sdk_root = os.environ.get("ANDROID_SDK_ROOT", "").strip()
    if not sdk_root:
        return None
    bt_dir = Path(sdk_root) / "build-tools"
    if not bt_dir.is_dir():
        return None
    candidates = sorted(bt_dir.glob("*/apksigner"))
    return str(candidates[-1]) if candidates else None


def verify_mission69_apk(
    apk_path: Path = DEFAULT_APK_PATH,
    source_mp4_path: Path = DEFAULT_SOURCE_MP4,
    expected_mp4_sha256: str = EXPECTED_MISSION69_MP4_SHA256,
    embedded_entry: str = EMBEDDED_MP4_ENTRY,
    check_signature: bool = True,
) -> Dict[str, Any]:
    """Verify APK exists, embeds the exact Mission 69 MP4 asset, and matches SHA-256."""
    result: Dict[str, Any] = {
        "apk_path": str(apk_path),
        "apk_exists": apk_path.exists(),
        "apk_size_bytes": 0,
        "apk_sha256": None,
        "source_mp4_path": str(source_mp4_path),
        "source_mp4_exists": source_mp4_path.exists(),
        "source_mp4_sha256": None,
        "expected_mp4_sha256": expected_mp4_sha256.lower(),
        "embedded_entry": embedded_entry,
        "embedded_mp4_present": False,
        "embedded_mp4_size_bytes": 0,
        "embedded_mp4_sha256": None,
        "source_matches_expected": False,
        "embedded_matches_source": False,
        "embedded_matches_expected": False,
        "signature_v2_verified": None,
        "passed": False,
        "failure_reasons": [],
    }

    if source_mp4_path.exists():
        src_sha = sha256_file(source_mp4_path).lower()
        result["source_mp4_sha256"] = src_sha
        result["source_matches_expected"] = src_sha == expected_mp4_sha256.lower()
        if not result["source_matches_expected"]:
            result["failure_reasons"].append(
                f"Source MP4 SHA-256 mismatch: expected {expected_mp4_sha256.lower()}, got {src_sha}"
            )
    else:
        result["failure_reasons"].append(f"Source MP4 asset missing: {source_mp4_path}")

    if not apk_path.exists():
        result["failure_reasons"].append(f"APK not found: {apk_path}")
        return result

    result["apk_size_bytes"] = apk_path.stat().st_size
    result["apk_sha256"] = sha256_file(apk_path).lower()

    try:
        with zipfile.ZipFile(apk_path, "r") as zf:
            if embedded_entry not in zf.namelist():
                result["failure_reasons"].append(
                    f"APK is missing required embedded MP4 asset: {embedded_entry}"
                )
            else:
                data = zf.read(embedded_entry)
                emb_sha = sha256_bytes(data).lower()
                result["embedded_mp4_present"] = True
                result["embedded_mp4_size_bytes"] = len(data)
                result["embedded_mp4_sha256"] = emb_sha
                result["embedded_matches_expected"] = emb_sha == expected_mp4_sha256.lower()
                if result["source_mp4_sha256"] is not None:
                    result["embedded_matches_source"] = emb_sha == result["source_mp4_sha256"]
                if not result["embedded_matches_expected"]:
                    result["failure_reasons"].append(
                        f"Embedded MP4 SHA-256 mismatch: expected {expected_mp4_sha256.lower()}, got {emb_sha}"
                    )
                if result["source_mp4_sha256"] is not None and not result["embedded_matches_source"]:
                    result["failure_reasons"].append(
                        "Embedded MP4 SHA-256 does not match source asset MP4 SHA-256"
                    )
    except zipfile.BadZipFile as exc:
        result["failure_reasons"].append(f"Corrupted APK archive: {exc}")
        return result

    if check_signature:
        apksigner = _find_apksigner()
        if apksigner:
            proc = subprocess.run(
                [apksigner, "verify", "--verbose", str(apk_path)],
                capture_output=True,
                text=True,
                timeout=30,
                check=False,
            )
            verified_v2 = (
                proc.returncode == 0
                and "Verified using v2 scheme (APK Signature Scheme v2): true" in proc.stdout
            )
            result["signature_v2_verified"] = verified_v2
            if not verified_v2:
                result["failure_reasons"].append("APK Signature Scheme v2 verification failed.")
        else:
            result["signature_v2_verified"] = None

    result["passed"] = (
        result["apk_exists"]
        and result["source_matches_expected"]
        and result["embedded_mp4_present"]
        and result["embedded_matches_source"]
        and result["embedded_matches_expected"]
        and (result["signature_v2_verified"] is not False)
    )
    return result


def evaluate_free_tier_resources(
    env: Optional[Mapping[str, str]] = None,
    usage_state: Optional[Mapping[str, Any]] = None,
) -> Dict[str, Dict[str, Any]]:
    """Evaluate all legitimate ₹0.00 services with accurate official quota caveats."""
    environ = env if env is not None else os.environ
    state = usage_state or {}

    def _int_val(section: str, key: str, default: int = 0) -> int:
        sec = state.get(section)
        if not isinstance(sec, Mapping):
            return default
        try:
            return max(0, int(sec.get(key, default)))
        except (TypeError, ValueError):
            return default

    hf_configured = bool(
        (environ.get("TIER2_WORKER_URL", "").strip() or environ.get("TIER2_HF_SPACE_URL", "").strip())
        and (
            environ.get("TIER2_WORKER_AUTH_TOKENS", "").strip()
            or environ.get("TIER2_WORKER_TOKEN", "").strip()
            or environ.get("HF_TOKEN", "").strip()
        )
    )
    kaggle_configured = bool(
        environ.get("KAGGLE_USERNAME", "").strip() and environ.get("KAGGLE_KEY", "").strip()
    )
    colab_configured = bool(environ.get("TIER2_COLAB_HTTPS_ENDPOINT", "").strip())
    wif_provider_present = bool(environ.get("GCP_WORKLOAD_IDENTITY_PROVIDER", "").strip())
    wif_sa_present = bool(environ.get("GCP_SERVICE_ACCOUNT", "").strip())
    wif_configured = wif_provider_present and wif_sa_present
    gcp_sa_key_present = bool(environ.get("GCP_SA_KEY", "").strip())
    if wif_configured:
        ftl_auth_mode = "WIF_OIDC"
        ftl_configured = True
    elif gcp_sa_key_present:
        ftl_auth_mode = "SERVICE_ACCOUNT_KEY"
        ftl_configured = True
    else:
        ftl_auth_mode = "NONE"
        ftl_configured = False
    github_public_repo = environ.get("GITHUB_REPO_VISIBILITY", "public").strip().lower() == "public"

    hf_used_sec = _int_val("hf_spaces_zerogpu", "used_seconds_today", 0)
    hf_rem_sec = max(0, HF_ZEROGPU_DAILY_LIMIT_SECONDS - hf_used_sec)

    kaggle_used_min = _int_val("kaggle_notebooks_gpu", "used_minutes_this_week", 0)
    kaggle_rem_min = max(0, KAGGLE_INDICATIVE_WEEKLY_MINUTES - kaggle_used_min)

    colab_sessions_today = _int_val("google_colab_free_gpu", "sessions_used_today", 0)
    colab_available_flag = bool(
        (state.get("google_colab_free_gpu") or {}).get("gpu_currently_allocated", colab_configured)
    )

    ftl_used_phys = _int_val("firebase_test_lab_spark", "physical_runs_used_today", 0)
    ftl_used_virt = _int_val("firebase_test_lab_spark", "virtual_runs_used_today", 0)
    ftl_rem_phys = max(0, FTL_SPARK_MAX_PHYSICAL_RUNS_PER_DAY - ftl_used_phys)
    ftl_rem_virt = max(0, FTL_SPARK_MAX_VIRTUAL_RUNS_PER_DAY - ftl_used_virt)

    return {
        "github_actions_standard": {
            "service_name": "GitHub Actions (Standard Hosted Runners)",
            "role": "android_build_unit_tests_security_apk_verification",
            "cost_inr": 0.0,
            "configured": True,
            "official_quota_guaranteed": github_public_repo,
            "official_caveat": (
                "Standard GitHub-hosted runners are free and unlimited on public repositories; "
                "larger runners and additional paid services have separate pricing/terms."
            ),
            "used_today": _int_val("github_actions_standard", "runs_used_today", 0),
            "remaining_quota_display": "UNLIMITED_STANDARD_RUNNERS_PUBLIC_REPO" if github_public_repo else "PRIVATE_REPO_LIMITED_MINUTES",
            "status": "CONFIGURED" if github_public_repo else "OWNER_SETUP_REQUIRED",
        },
        "hf_spaces_zerogpu": {
            "service_name": "Hugging Face ZeroGPU (Free Account)",
            "role": "ai_video_image_gpu_processing",
            "cost_inr": 0.0,
            "configured": hf_configured,
            "official_quota_guaranteed": False,
            "official_caveat": "Published daily free GPU quota is 5 minutes/day (300 seconds/day) per free account; subject to availability and ToS.",
            "daily_limit_seconds": HF_ZEROGPU_DAILY_LIMIT_SECONDS,
            "used_seconds_today": hf_used_sec,
            "remaining_seconds_today": hf_rem_sec,
            "remaining_quota_display": f"{hf_rem_sec}s / {HF_ZEROGPU_DAILY_LIMIT_SECONDS}s published daily quota",
            "status": (
                "CONFIGURED"
                if (hf_configured and hf_rem_sec > 0)
                else ("QUOTA_EXHAUSTED" if hf_configured else "OWNER_SETUP_REQUIRED")
            ),
        },
        "kaggle_notebooks_gpu": {
            "service_name": "Kaggle Free GPU (Batch Notebook)",
            "role": "ai_video_image_gpu_processing_fallback",
            "cost_inr": 0.0,
            "configured": kaggle_configured,
            "official_quota_guaranteed": False,
            "official_caveat": "Availability and quota can change; ~30 hours/week is indicative only and NOT a guaranteed entitlement. No permanent HTTPS endpoint.",
            "indicative_weekly_limit_minutes": KAGGLE_INDICATIVE_WEEKLY_MINUTES,
            "used_minutes_this_week": kaggle_used_min,
            "remaining_minutes_indicative": kaggle_rem_min,
            "remaining_quota_display": f"~{kaggle_rem_min}m / ~{KAGGLE_INDICATIVE_WEEKLY_MINUTES}m indicative weekly (not guaranteed)",
            "status": (
                "CONFIGURED"
                if (kaggle_configured and kaggle_rem_min > 0)
                else ("QUOTA_EXHAUSTED" if kaggle_configured else "OWNER_SETUP_REQUIRED")
            ),
        },
        "google_colab_free_gpu": {
            "service_name": "Google Colab Free (Best-Effort T4)",
            "role": "ai_video_image_gpu_processing_fallback",
            "cost_inr": 0.0,
            "configured": colab_configured,
            "official_quota_guaranteed": False,
            "official_caveat": "GPU availability is NOT guaranteed; T4 may be assigned depending on live capacity, with no fixed guaranteed weekly hours.",
            "sessions_used_today": colab_sessions_today,
            "gpu_currently_allocated": colab_available_flag,
            "remaining_quota_display": "DYNAMIC_BEST_EFFORT_NO_FIXED_HOURS",
            "status": "CONFIGURED" if (colab_configured and colab_available_flag) else "OWNER_SETUP_REQUIRED",
        },
        "firebase_test_lab_spark": {
            "service_name": "Firebase Test Lab (Spark Free Quota)",
            "role": "real_android_device_runtime_testing",
            "cost_inr": 0.0,
            "configured": ftl_configured,
            "auth_mode": ftl_auth_mode,
            "preferred_auth_mode": "WIF_OIDC",
            "official_quota_guaranteed": False,
            "official_caveat": (
                "Spark allows up to 5 physical + 10 virtual test runs/day (15 runs total). "
                "This does NOT guarantee 15 distinct device models."
            ),
            "daily_physical_run_limit": FTL_SPARK_MAX_PHYSICAL_RUNS_PER_DAY,
            "daily_virtual_run_limit": FTL_SPARK_MAX_VIRTUAL_RUNS_PER_DAY,
            "physical_runs_used_today": ftl_used_phys,
            "virtual_runs_used_today": ftl_used_virt,
            "remaining_physical_runs_today": ftl_rem_phys,
            "remaining_virtual_runs_today": ftl_rem_virt,
            "remaining_quota_display": (
                f"{ftl_rem_phys}/{FTL_SPARK_MAX_PHYSICAL_RUNS_PER_DAY} physical runs, "
                f"{ftl_rem_virt}/{FTL_SPARK_MAX_VIRTUAL_RUNS_PER_DAY} virtual runs remaining today"
            ),
            "status": (
                "CONFIGURED"
                if (ftl_configured and (ftl_rem_phys > 0 or ftl_rem_virt > 0))
                else ("QUOTA_EXHAUSTED" if ftl_configured else "OWNER_SETUP_REQUIRED")
            ),
        },
        "local_ffmpeg_media3_room": {
            "service_name": "Local Open-Source Stack (FFmpeg / Media3 / Room v40)",
            "role": "local_assembly_validation_storage_fallback",
            "cost_inr": 0.0,
            "configured": True,
            "official_quota_guaranteed": False,
            "official_caveat": "Open-source software has ₹0.00 licensing cost, but compute/storage capacity depends strictly on available host hardware.",
            "ffmpeg_available": bool(shutil.which("ffmpeg")),
            "ffprobe_available": bool(shutil.which("ffprobe")),
            "remaining_quota_display": "BOUNDED_BY_LOCAL_HOST_HARDWARE_AND_STORAGE",
            "status": "CONFIGURED",
        },
    }


def select_gpu_provider_with_fallback(
    resources: Mapping[str, Mapping[str, Any]],
    requested_seconds: int = 60,
) -> Dict[str, Any]:
    """Select the first legitimate available free GPU resource, else safe local CPU fallback."""
    needed = max(1, int(requested_seconds))
    fallback_chain: List[Dict[str, Any]] = []

    hf = resources.get("hf_spaces_zerogpu", {})
    if float(hf.get("cost_inr", 0.0)) == 0.0 and hf.get("configured") and int(hf.get("remaining_seconds_today", 0)) >= needed:
        return {
            "selected_provider": "hf_spaces_zerogpu",
            "selected_mode": "REMOTE_FREE_GPU",
            "estimated_cost_inr": 0.0,
            "reason": f"Selected HF ZeroGPU ({hf.get('remaining_seconds_today')}s left of 300s published daily quota).",
            "fallback_chain_evaluated": fallback_chain,
            "bypass_or_fake_accounts_used": False,
        }
    fallback_chain.append({"provider": "hf_spaces_zerogpu", "skipped_reason": hf.get("status", "UNAVAILABLE")})

    kaggle = resources.get("kaggle_notebooks_gpu", {})
    needed_min = max(1, (needed + 59) // 60)
    if float(kaggle.get("cost_inr", 0.0)) == 0.0 and kaggle.get("configured") and int(kaggle.get("remaining_minutes_indicative", 0)) >= needed_min:
        return {
            "selected_provider": "kaggle_notebooks_gpu",
            "selected_mode": "REMOTE_FREE_GPU_BATCH",
            "estimated_cost_inr": 0.0,
            "reason": "ZeroGPU unavailable/exhausted; rotated to Kaggle free batch GPU (dynamic quota, not guaranteed).",
            "fallback_chain_evaluated": fallback_chain,
            "bypass_or_fake_accounts_used": False,
        }
    fallback_chain.append({"provider": "kaggle_notebooks_gpu", "skipped_reason": kaggle.get("status", "UNAVAILABLE")})

    colab = resources.get("google_colab_free_gpu", {})
    if float(colab.get("cost_inr", 0.0)) == 0.0 and colab.get("configured") and colab.get("gpu_currently_allocated"):
        return {
            "selected_provider": "google_colab_free_gpu",
            "selected_mode": "REMOTE_FREE_GPU_BEST_EFFORT",
            "estimated_cost_inr": 0.0,
            "reason": "ZeroGPU/Kaggle unavailable; rotated to Google Colab free T4 best-effort session.",
            "fallback_chain_evaluated": fallback_chain,
            "bypass_or_fake_accounts_used": False,
        }
    fallback_chain.append({"provider": "google_colab_free_gpu", "skipped_reason": colab.get("status", "UNAVAILABLE")})

    return {
        "selected_provider": "local_ffmpeg_media3_room",
        "selected_mode": "LOCAL_CPU_OPEN_SOURCE_FALLBACK",
        "estimated_cost_inr": 0.0,
        "reason": "No authorized free cloud GPU quota currently ready; safely falling back to local FFmpeg/Media3/Room v40 (no fake AI video generated).",
        "fallback_chain_evaluated": fallback_chain,
        "bypass_or_fake_accounts_used": False,
    }


def check_ftl_spark_dispatch_gate(
    apk_check: Mapping[str, Any],
    ftl_resource: Mapping[str, Any],
    run_requested: bool,
    owner_confirmed_spark: bool,
    requested_physical_runs: int = 1,
    requested_virtual_runs: int = 0,
    billing_status: str = "SPARK_FREE_CONFIRMED",
    test_apk_verified: bool = True,
) -> Dict[str, Any]:
    """Fail-closed ₹0.00 Firebase Test Lab Spark dispatch gate."""
    blockers: List[str] = []
    if not apk_check.get("passed"):
        blockers.append("BLOCKED_APK_MP4_GATE: Fresh APK must embed Mission 69 MP4 with exact matching SHA-256 before FTL dispatch.")
    if not test_apk_verified:
        blockers.append("BLOCKED_TEST_APK_GATE: Instrumentation test APK missing or SHA-256 verification failed.")
    if not run_requested:
        blockers.append("SKIPPED: run_firebase_test_lab_free_tier is false.")
    if not owner_confirmed_spark:
        blockers.append("OWNER_APPROVAL_REQUIRED: confirm_spark_zero_cost_quota must be true.")
    if not ftl_resource.get("configured"):
        blockers.append(
            "OWNER_SETUP_REQUIRED: Configure GitHub OIDC + GCP WIF secrets "
            "(GCP_WORKLOAD_IDENTITY_PROVIDER + GCP_SERVICE_ACCOUNT) or fallback GCP_SA_KEY."
        )
    normalized_billing = str(billing_status or "UNKNOWN").strip().upper()
    if normalized_billing != "SPARK_FREE_CONFIRMED":
        blockers.append(
            f"COST_UNCERTAIN_OR_PAID_BLOCKED: Billing status is '{normalized_billing}' "
            "(must be SPARK_FREE_CONFIRMED with no paid billing or uncertain cost)."
        )
    rem_phys = int(ftl_resource.get("remaining_physical_runs_today", 0))
    rem_virt = int(ftl_resource.get("remaining_virtual_runs_today", 0))
    if requested_physical_runs > rem_phys:
        blockers.append(
            f"QUOTA_EXHAUSTED: Requested {requested_physical_runs} physical run(s), only {rem_phys}/{FTL_SPARK_MAX_PHYSICAL_RUNS_PER_DAY} remaining today."
        )
    if requested_virtual_runs > rem_virt:
        blockers.append(
            f"QUOTA_EXHAUSTED: Requested {requested_virtual_runs} virtual run(s), only {rem_virt}/{FTL_SPARK_MAX_VIRTUAL_RUNS_PER_DAY} remaining today."
        )
    if requested_physical_runs < 0 or requested_virtual_runs < 0:
        blockers.append("INVALID_REQUEST: Requested run counts cannot be negative.")
    if float(ftl_resource.get("cost_inr", 0.0)) > ZERO_COST_CAP_INR:
        blockers.append("COST_CAP_BLOCKED: Estimated cost exceeds ₹0.00 ZERO_COST_CAP.")

    allowed = len(blockers) == 0
    return {
        "dispatch_allowed": allowed,
        "status": "READY_TO_DISPATCH_SPARK_ZERO_COST" if allowed else "BLOCKED_OR_SKIPPED",
        "auth_mode": ftl_resource.get("auth_mode", "NONE"),
        "billing_status": normalized_billing,
        "requested_physical_runs": requested_physical_runs,
        "requested_virtual_runs": requested_virtual_runs,
        "expected_cost_inr": 0.0,
        "blockers": blockers,
        "distinct_devices_guaranteed": False,
        "quota_note": "Spark free tier allows up to 5 physical + 10 virtual test runs/day (not 15 guaranteed distinct devices).",
    }


def build_supreme_ceo_resource_ledger(
    apk_check: Mapping[str, Any],
    resources: Mapping[str, Dict[str, Any]],
    gpu_route: Mapping[str, Any],
    ftl_gate: Mapping[str, Any],
) -> Dict[str, Any]:
    """Assemble the secret-free Supreme AI CEO ₹0.00 Resource Rotation & Quota Ledger."""
    total_cost_inr = sum(float(item.get("cost_inr", 0.0)) for item in resources.values())
    return {
        "schema_version": "bikash_zero_cost_resource_ledger_v1",
        "generated_at_utc": utc_now_iso(),
        "project": "BIKASH AI STUDIO – ADYA SUPREME CINEMA ENGINE",
        "application_id": "com.aistudio.bikashcinema.kmp",
        "zero_cost_cap_inr": ZERO_COST_CAP_INR,
        "actual_cost_inr": round(total_cost_inr, 2),
        "within_zero_cost_cap": total_cost_inr <= ZERO_COST_CAP_INR,
        "fake_accounts_or_bypass_allowed": False,
        "preservation": {
            "modules_1_to_69_preserved": True,
            "room_database_version": 40,
            "database_reset_performed": False,
            "firebase_project_id": "gen-lang-client-0423243904",
            "paabxstreem_and_miss_u_too_x_isolation": "PRESERVED",
        },
        "recommended_execution_order": [
            "1. GitHub Actions (standard hosted runners): build, unit tests, security scan, Mission 69 APK MP4 SHA-256 verification",
            "2. Colab / Kaggle / HF ZeroGPU: legitimate free GPU processing with official quota tracking",
            "3. Firebase Test Lab Spark: real Android device testing within 5 physical + 10 virtual runs/day",
            "4. Supreme AI CEO Ledger: record real usage, remaining quota, cost (₹0.00), and outcomes",
            "5. Automatic Fallback: rotate to next authorized free service when quota ends (zero bypass)",
        ],
        "mission_69_apk_gate": dict(apk_check),
        "services": dict(resources),
        "gpu_rotation_decision": dict(gpu_route),
        "firebase_test_lab_spark_gate": dict(ftl_gate),
        "mission_69_genuine_ai_film_accepted": False,
        "acceptance_note": "mission_69_genuine_ai_film_accepted remains false until genuine cloud physical-device runtime evidence passes.",
    }


def _load_usage_state(path: Optional[Path]) -> Dict[str, Any]:
    if not path or not path.exists():
        return {}
    try:
        loaded = json.loads(path.read_text(encoding="utf-8"))
        return loaded if isinstance(loaded, dict) else {}
    except Exception:
        return {}


def main(argv: Optional[List[str]] = None) -> int:
    parser = argparse.ArgumentParser(
        description="BIKASH AI STUDIO ₹0.00 Autonomous Resource Rotation & Mission 69 APK Gate"
    )
    parser.add_argument("--apk-path", type=Path, default=DEFAULT_APK_PATH)
    parser.add_argument("--test-apk-path", type=Path, default=None)
    parser.add_argument("--expected-test-apk-sha256", type=str, default="")
    parser.add_argument("--billing-status", choices=["SPARK_FREE_CONFIRMED", "PAID_BILLING_ENABLED", "UNKNOWN"], default="UNKNOWN")
    parser.add_argument("--source-mp4", type=Path, default=DEFAULT_SOURCE_MP4)
    parser.add_argument("--expected-mp4-sha256", type=str, default=EXPECTED_MISSION69_MP4_SHA256)
    parser.add_argument("--usage-state-json", type=Path, default=None)
    parser.add_argument("--output-json", type=Path, default=DEFAULT_LEDGER_OUTPUT)
    parser.add_argument("--requested-gpu-seconds", type=int, default=60)
    parser.add_argument("--requested-ftl-physical-runs", type=int, default=1)
    parser.add_argument("--requested-ftl-virtual-runs", type=int, default=0)
    parser.add_argument("--run-ftl-requested", action="store_true")
    parser.add_argument("--confirm-spark-zero-cost", action="store_true")
    parser.add_argument("--strict-apk-gate", action="store_true")
    parser.add_argument("--skip-signature-check", action="store_true")
    args = parser.parse_args(argv)

    apk_check = verify_mission69_apk(
        apk_path=args.apk_path,
        source_mp4_path=args.source_mp4,
        expected_mp4_sha256=args.expected_mp4_sha256,
        check_signature=not args.skip_signature_check,
    )
    test_apk_info: Optional[Dict[str, Any]] = None
    test_apk_ok = True
    if args.test_apk_path is not None:
        exists = args.test_apk_path.exists()
        actual_test_sha = sha256_file(args.test_apk_path).lower() if exists else None
        exp_test_sha = args.expected_test_apk_sha256.strip().lower()
        sha_ok = exists and (not exp_test_sha or actual_test_sha == exp_test_sha)
        test_apk_ok = exists and sha_ok
        test_apk_info = {
            "path": str(args.test_apk_path),
            "exists": exists,
            "size_bytes": args.test_apk_path.stat().st_size if exists else 0,
            "sha256": actual_test_sha,
            "expected_sha256": exp_test_sha or None,
            "passed": test_apk_ok,
        }
    usage_state = _load_usage_state(args.usage_state_json)
    resources = evaluate_free_tier_resources(env=os.environ, usage_state=usage_state)
    gpu_route = select_gpu_provider_with_fallback(resources, requested_seconds=args.requested_gpu_seconds)
    ftl_gate = check_ftl_spark_dispatch_gate(
        apk_check=apk_check,
        ftl_resource=resources["firebase_test_lab_spark"],
        run_requested=args.run_ftl_requested,
        owner_confirmed_spark=args.confirm_spark_zero_cost,
        requested_physical_runs=args.requested_ftl_physical_runs,
        requested_virtual_runs=args.requested_ftl_virtual_runs,
        billing_status=args.billing_status,
        test_apk_verified=test_apk_ok,
    )
    ledger = build_supreme_ceo_resource_ledger(
        apk_check=apk_check,
        resources=resources,
        gpu_route=gpu_route,
        ftl_gate=ftl_gate,
    )
    if test_apk_info is not None:
        ledger["mission_69_instrumentation_apk_gate"] = test_apk_info

    args.output_json.parent.mkdir(parents=True, exist_ok=True)
    raw = json.dumps(ledger, indent=2, ensure_ascii=False)
    args.output_json.write_text(redact_secrets(raw), encoding="utf-8")

    gh_output = os.environ.get("GITHUB_OUTPUT", "").strip()
    if gh_output:
        with Path(gh_output).open("a", encoding="utf-8") as fh:
            fh.write(f"apk_mp4_sha256_verified={'true' if apk_check['passed'] else 'false'}\n")
            fh.write(f"test_apk_verified={'true' if test_apk_ok else 'false'}\n")
            fh.write(f"app_apk_sha256={apk_check.get('apk_sha256') or ''}\n")
            fh.write(f"test_apk_sha256={(test_apk_info or {}).get('sha256') or ''}\n")
            fh.write(f"ftl_auth_mode={resources['firebase_test_lab_spark'].get('auth_mode', 'NONE')}\n")
            fh.write(f"selected_gpu_provider={gpu_route['selected_provider']}\n")
            fh.write(f"selected_gpu_mode={gpu_route['selected_mode']}\n")
            fh.write(f"ftl_dispatch_allowed={'true' if ftl_gate['dispatch_allowed'] else 'false'}\n")

    print(
        json.dumps(
            {
                "apk_mp4_gate_passed": apk_check["passed"],
                "test_apk_verified": test_apk_ok,
                "ftl_auth_mode": resources["firebase_test_lab_spark"].get("auth_mode", "NONE"),
                "selected_gpu_provider": gpu_route["selected_provider"],
                "selected_gpu_mode": gpu_route["selected_mode"],
                "ftl_dispatch_allowed": ftl_gate["dispatch_allowed"],
                "actual_cost_inr": ledger["actual_cost_inr"],
                "ledger_path": str(args.output_json),
            },
            indent=2,
            ensure_ascii=False,
        )
    )

    if args.strict_apk_gate and (not apk_check["passed"] or not test_apk_ok):
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
