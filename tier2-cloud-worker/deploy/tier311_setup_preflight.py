"""Tier 3.1.1 Deployment Readiness, Free GPU Audit & Secret Hygiene Preflight Script.

Verifies without touching paid services or exposing secrets:
1. All required deployment artifacts exist (HF ZeroGPU manifest, Gradio bridge, Dockerfile, CI workflow, Hindi guide).
2. HF_SPACE_README.md declares `sdk: gradio` and `app_file: deploy/hf_zerogpu_app.py` (mandatory for no-card ZeroGPU).
3. Zero hardcoded tokens or API keys exist in deployment files.
4. Honest host GPU, model-specific availability, and ₹0.00 budget cap reporting.
"""

from __future__ import annotations

import json
import re
import sys
from pathlib import Path
from typing import Any, Dict, List

WORKER_ROOT = Path(__file__).resolve().parents[1]
REPO_ROOT = WORKER_ROOT.parent
if str(WORKER_ROOT) not in sys.path:
    sys.path.insert(0, str(WORKER_ROOT))

from deploy.startup_check import run_preflight_audit  # noqa: E402

SECRET_LEAK_REGEX = re.compile(r"(AIza[0-9A-Za-z_-]{35}|sk-[0-9A-Za-z]{32,}|hf_[0-9A-Za-z]{24,})")
EXPECTED_FIREBASE_PROJECT_ID = "gen-lang-client-0423243904"

REQUIRED_REPO_FILES = [
    "tier2-cloud-worker/deploy/HF_SPACE_README.md",
    "tier2-cloud-worker/deploy/hf_zerogpu_app.py",
    "tier2-cloud-worker/deploy/requirements-hf-zerogpu.txt",
    "tier2-cloud-worker/deploy/packages.txt",
    "tier2-cloud-worker/deploy/live_gpu_acceptance_probe.py",
    "tier2-cloud-worker/deploy/ZERO_COST_ACTIVATION_GUIDE.md",
    "tier2-cloud-worker/deploy/startup_check.py",
    "tier2-cloud-worker/Dockerfile",
    "tier2-cloud-worker/app.py",
    ".github/workflows/phase57-supreme-cloud-android-lab.yml",
    "docs/OWNER_SETUP_HINDI_GUIDE.md",
]


def audit_tier311_setup_readiness(repo_root: Path | None = None, state_dir: Path | None = None) -> Dict[str, Any]:
    root = repo_root or REPO_ROOT
    missing_files: List[str] = []
    present_files: List[str] = []
    secret_leaks: List[str] = []

    for rel in REQUIRED_REPO_FILES:
        path = root / rel
        if path.exists() and path.is_file():
            present_files.append(rel)
            content = path.read_text(encoding="utf-8", errors="ignore")
            if SECRET_LEAK_REGEX.search(content):
                secret_leaks.append(rel)
        else:
            missing_files.append(rel)

    hf_readme = root / "tier2-cloud-worker/deploy/HF_SPACE_README.md"
    hf_text = hf_readme.read_text(encoding="utf-8", errors="ignore") if hf_readme.exists() else ""
    hf_bridge = root / "tier2-cloud-worker/deploy/hf_zerogpu_app.py"
    hf_bridge_text = hf_bridge.read_text(encoding="utf-8", errors="ignore") if hf_bridge.exists() else ""
    hf_reqs = root / "tier2-cloud-worker/deploy/requirements-hf-zerogpu.txt"
    hf_reqs_text = hf_reqs.read_text(encoding="utf-8", errors="ignore") if hf_reqs.exists() else ""
    app_py = root / "tier2-cloud-worker/app.py"
    app_py_text = app_py.read_text(encoding="utf-8", errors="ignore") if app_py.exists() else ""

    port_env_handling_valid = 'os.environ.get("PORT", "7860")' in hf_bridge_text
    bearer_auth_guard_valid = ("def require_bearer" in app_py_text) and ("Depends(require_bearer)" in app_py_text)

    hf_gradio_sdk_valid = (
        ("sdk: gradio" in hf_text)
        and ("app_file: deploy/hf_zerogpu_app.py" in hf_text)
        and ("_execute_on_zerogpu" in hf_bridge_text and "gpu_decorator(duration=120)" in hf_bridge_text)
        and port_env_handling_valid
        and ("gradio" in hf_reqs_text and "spaces" in hf_reqs_text and "diffusers" in hf_reqs_text)
    )

    workflow_file = root / ".github/workflows/phase57-supreme-cloud-android-lab.yml"
    wf_text = workflow_file.read_text(encoding="utf-8", errors="ignore") if workflow_file.exists() else ""
    google_services_file = root / "app/google-services.json"
    google_services_present = google_services_file.exists()
    gs_project_id = ""
    if google_services_present:
        try:
            gs_data = json.loads(google_services_file.read_text(encoding="utf-8"))
            gs_project_id = str(gs_data.get("project_info", {}).get("project_id", ""))
        except Exception:
            gs_project_id = ""

    if google_services_present:
        ftl_project_parity = bool(gs_project_id) and (gs_project_id in wf_text)
        ftl_project_source = "google_services_json"
    else:
        ftl_project_parity = EXPECTED_FIREBASE_PROJECT_ID in wf_text
        ftl_project_source = "expected_project_id_google_services_absent"

    ci_checks = {
        "kvm_emulator_matrix_configured": "reactivecircus/android-emulator-runner@v2" in wf_text,
        "firebase_test_lab_physical_configured": "gcloud firebase test android run" in wf_text,
        "firebase_test_lab_project_id_matches_google_services": ftl_project_parity,
        "tier3_tests_included": "com.example.tier3.*" in wf_text,
        "mediacodec_and_mediastore_checks": ("dumpsys media.codec" in wf_text and "content://media/external/video/media" in wf_text),
        "redacts_secrets_from_logcat": "[REDACTED_TOKEN]" in wf_text,
    }

    worker_preflight = run_preflight_audit(state_dir=state_dir)

    free_gpu_options = [
        {
            "id": "hf_spaces_zerogpu",
            "requires_credit_card": False,
            "permanent_https": True,
            "budget_inr": 0.0,
            "manifest_valid": hf_gradio_sdk_valid,
        },
        {
            "id": "self_hosted_nvidia_docker",
            "requires_credit_card": False,
            "permanent_https": True,
            "budget_inr": 0.0,
            "manifest_valid": (root / "tier2-cloud-worker/Dockerfile").exists(),
        },
        {
            "id": "kaggle_dual_t4",
            "requires_credit_card": False,
            "permanent_https": False,
            "budget_inr": 0.0,
            "note": "Temporary 30h/week batch notebook only",
        },
        {
            "id": "google_colab_free",
            "requires_credit_card": False,
            "permanent_https": False,
            "budget_inr": 0.0,
            "note": "Temporary T4 notebook session only",
        },
        {
            "id": "modal_starter_conditional",
            "requires_credit_card": True,
            "permanent_https": True,
            "budget_inr": 0.0,
            "note": "Conditional $30/mo credit tier — REQUIRES credit card on file; do not activate without Owner approval",
        },
    ]

    bundle_zip_path = root / "BIKASH_TIER2_HF_ZEROGPU_SPACE_BUNDLE.zip"
    bundle_zip_synced = False
    if bundle_zip_path.exists():
        try:
            import zipfile

            with zipfile.ZipFile(bundle_zip_path, "r") as zf:
                bundle_names = set(zf.namelist())
                bundle_zip_synced = (
                    zf.testzip() is None
                    and {"README.md", "requirements.txt", "packages.txt", "app.py", "deploy/hf_zerogpu_app.py", "tier2_worker/ott_streaming.py"}.issubset(bundle_names)
                    and (not app_py.exists() or zf.read("app.py").decode("utf-8", errors="ignore") == app_py_text)
                    and (not hf_bridge.exists() or zf.read("deploy/hf_zerogpu_app.py").decode("utf-8", errors="ignore") == hf_bridge_text)
                )
        except Exception:
            bundle_zip_synced = False

    all_files_ready = (
        (len(missing_files) == 0)
        and (len(secret_leaks) == 0)
        and hf_gradio_sdk_valid
        and bearer_auth_guard_valid
        and all(ci_checks.values())
    )
    live_gpu_verified = bool(worker_preflight["gpu_available"] and worker_preflight["auth_configured"])

    return {
        "phase": "TIER_3_1_1",
        "acceptance_phase": "TIER_3_2_1",
        "budget_cap_inr": 0.0,
        "actual_spent_inr": worker_preflight["actual_spent_inr"],
        "deployment_files_ready": all_files_ready,
        "bundle_zip_synced": bundle_zip_synced,
        "ott_streaming_module_ready": (root / "tier2-cloud-worker/tier2_worker/ott_streaming.py").exists(),
        "present_files": present_files,
        "missing_files": missing_files,
        "secret_leaks_detected": secret_leaks,
        "hf_zerogpu_manifest_valid": hf_gradio_sdk_valid,
        "hf_zerogpu_inference_gpu_wrapped": ("_execute_on_zerogpu" in hf_bridge_text and "gpu_decorator(duration=120)" in hf_bridge_text),
        "hf_zerogpu_runtime_requirements_ready": ("gradio" in hf_reqs_text and "spaces" in hf_reqs_text and "diffusers" in hf_reqs_text),
        "port_env_handling_valid": port_env_handling_valid,
        "bearer_auth_guard_valid": bearer_auth_guard_valid,
        "google_services_present": google_services_present,
        "firebase_test_lab_project_id_source": ftl_project_source,
        "firebase_test_lab_project_parity": ci_checks["firebase_test_lab_project_id_matches_google_services"],
        "android_cloud_lab_workflow_checks": ci_checks,
        "free_gpu_options": free_gpu_options,
        "host_gpu_available": worker_preflight["gpu_available"],
        "host_gpu_name": worker_preflight["gpu_name"],
        "live_gpu_verified": live_gpu_verified,
        "models_readiness": worker_preflight["models_readiness"],
        "remaining_blockers": worker_preflight["blockers"],
    }


if __name__ == "__main__":  # pragma: no cover
    print(json.dumps(audit_tier311_setup_readiness(), indent=2))
