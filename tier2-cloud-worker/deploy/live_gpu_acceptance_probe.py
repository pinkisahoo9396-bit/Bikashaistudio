"""TIER 3.2.3 — Real Cloud GPU Live Acceptance Probe (Zero Fabrication, ₹0.00 Cap).

Executes against a deployed HTTPS Tier 2 Cloud GPU Worker (e.g. Hugging Face Spaces ZeroGPU):
1. Probes `GET /health?probe_gpu=true` and verifies HTTPS, Bearer auth readiness, CUDA GPU, and ₹0.00 spend.
2. Runs genuine `POST /v1/generate/image` (`flux_1_schnell`), downloads binary, validates PNG signature + dims + SHA-256.
3. Runs genuine `POST /v1/generate/video` (`ltx_video`), downloads binary, validates ISO-BMFF MP4 + codec + duration + SHA-256.
4. Writes secret-free cryptographic evidence JSON (`tier323_live_gpu_evidence.json`).

Usage (never pass tokens in code or commit them):
    TIER2_WORKER_URL="https://<your-space>.hf.space" \\
    TIER2_WORKER_AUTH_TOKENS="<your-token>" \\
    python3 tier2-cloud-worker/deploy/live_gpu_acceptance_probe.py
"""

from __future__ import annotations

import hashlib
import json
import os
import shutil
import subprocess
import sys
import time
import urllib.error
import urllib.request
from datetime import datetime, timezone
from pathlib import Path
from typing import Any, Dict, Optional, Tuple

ROOT = Path(__file__).resolve().parents[1]
if str(ROOT) not in sys.path:
    sys.path.insert(0, str(ROOT))

from tier2_worker.validators import validate_image_file, validate_mp4_file, validate_wav_file  # noqa: E402


def _utc_now_iso() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def _sha256_text(text: str) -> str:
    return hashlib.sha256(text.strip().encode("utf-8")).hexdigest()


def _verify_media_decode(media_path: Path) -> Dict[str, Any]:
    ffmpeg_bin = shutil.which("ffmpeg")
    if not ffmpeg_bin:
        return {"decode_status": "FFMPEG_NOT_INSTALLED", "decode_rc": None, "decode_errors": None}
    proc = subprocess.run(
        [ffmpeg_bin, "-v", "error", "-i", str(media_path), "-f", "null", "-"],
        capture_output=True,
        text=True,
        timeout=60,
    )
    err = proc.stderr.strip()
    return {
        "decode_status": "DECODE_OK" if (proc.returncode == 0 and not err) else "DECODE_FAILED",
        "decode_rc": proc.returncode,
        "decode_errors": err[:500] if err else "",
    }


def _extract_primary_token(raw_tokens: str) -> str:
    for part in raw_tokens.split(","):
        cleaned = part.strip()
        if cleaned:
            return cleaned
    return ""


def _http_json(
    url: str,
    method: str = "GET",
    token: Optional[str] = None,
    body: Optional[Dict[str, Any]] = None,
    timeout_sec: int = 180,
) -> Tuple[int, Dict[str, Any]]:
    headers = {"Accept": "application/json"}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    data = None
    if body is not None:
        headers["Content-Type"] = "application/json"
        data = json.dumps(body).encode("utf-8")
    req = urllib.request.Request(url, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=timeout_sec) as resp:
            raw = resp.read().decode("utf-8", errors="replace")
            return resp.status, json.loads(raw) if raw.strip() else {}
    except urllib.error.HTTPError as exc:
        err_raw = exc.read().decode("utf-8", errors="replace")
        try:
            parsed = json.loads(err_raw) if err_raw.strip() else {"error": str(exc)}
        except json.JSONDecodeError:
            parsed = {"error": err_raw or str(exc)}
        return exc.code, parsed


def _http_download(url: str, token: str, dest: Path, timeout_sec: int = 180) -> Tuple[int, Optional[str]]:
    req = urllib.request.Request(url, headers={"Authorization": f"Bearer {token}"}, method="GET")
    try:
        with urllib.request.urlopen(req, timeout=timeout_sec) as resp:
            dest.parent.mkdir(parents=True, exist_ok=True)
            dest.write_bytes(resp.read())
            return resp.status, None
    except urllib.error.HTTPError as exc:
        return exc.code, f"HTTP {exc.code}: {exc.reason}"


def _http_text(url: str, token: str, timeout_sec: int = 60) -> Tuple[int, str]:
    req = urllib.request.Request(url, headers={"Authorization": f"Bearer {token}"}, method="GET")
    try:
        with urllib.request.urlopen(req, timeout=timeout_sec) as resp:
            return resp.status, resp.read().decode("utf-8", errors="replace")
    except urllib.error.HTTPError as exc:
        return exc.code, exc.read().decode("utf-8", errors="replace")


def _persist_probe_evidence(out_dir: Path, report: Dict[str, Any]) -> Dict[str, Any]:
    out_dir.mkdir(parents=True, exist_ok=True)
    evidence_path = out_dir / "tier323_live_gpu_evidence.json"
    evidence_path.write_text(json.dumps(report, indent=2), encoding="utf-8")
    report["evidence_json_path"] = str(evidence_path)
    return report


def run_live_gpu_acceptance(
    worker_url: Optional[str] = None,
    bearer_token: Optional[str] = None,
    output_dir: Optional[Path] = None,
    allow_insecure_http_for_local_test: bool = False,
    preferred_video_model: Optional[str] = None,
) -> Dict[str, Any]:
    resolved_url = (worker_url or os.environ.get("TIER2_WORKER_URL", "")).strip().rstrip("/")
    resolved_token = _extract_primary_token(
        bearer_token or os.environ.get("TIER2_WORKER_AUTH_TOKENS", "") or os.environ.get("TIER2_WORKER_TOKEN", "")
    )
    out_dir = output_dir or (ROOT / "acceptance_evidence")
    selected_pref = (
        (preferred_video_model or os.environ.get("TIER2_ACCEPTANCE_VIDEO_MODEL", "ltx_video")).strip().lower()
    )
    if selected_pref not in ("ltx_video", "wan_2_1_1_3b"):
        selected_pref = "ltx_video"

    report: Dict[str, Any] = {
        "phase": "TIER_3_2_3_LIVE_GPU_ACCEPTANCE",
        "generated_at_utc": _utc_now_iso(),
        "endpoint_configured": bool(resolved_url),
        "hf_space_url_detected": ".hf.space" in resolved_url.lower(),
        "auth_token_configured": len(resolved_token) >= 16,
        "preferred_video_model": selected_pref,
        "budget_cap_inr": 0.0,
        "actual_cost_inr": 0.0,
        "health_status": "OWNER_SETUP_REQUIRED",
        "gpu_verified": False,
        "gpu_name": "NONE",
        "gpu_model": "NONE",
        "vram_total_mb": 0,
        "vram_free_mb": 0,
        "deployment_diagnostics": {},
        "model_loading_errors": [],
        "image_acceptance": {"status": "OWNER_SETUP_REQUIRED", "sha256": None, "size_bytes": 0, "file": None, "inference_time_ms": 0},
        "video_acceptance": {"status": "OWNER_SETUP_REQUIRED", "sha256": None, "size_bytes": 0, "file": None, "inference_time_ms": 0},
        "voice_acceptance": {"status": "OWNER_SETUP_REQUIRED", "sha256": None, "size_bytes": 0, "file": None, "inference_time_ms": 0},
        "ott_acceptance": {"status": "OWNER_SETUP_REQUIRED"},
        "model_provenance": [],
        "final_status": "OWNER_SETUP_REQUIRED",
        "live_gpu_acceptance_passed": False,
        "full_phase2_ai_assets_ready": False,
        "blocker": None,
    }

    if not resolved_url or len(resolved_token) < 16:
        report["blocker"] = (
            "OWNER_SETUP_REQUIRED: Set TIER2_WORKER_URL (https://...) and TIER2_WORKER_AUTH_TOKENS (>=16 chars)."
        )
        return _persist_probe_evidence(out_dir, report)

    if not allow_insecure_http_for_local_test and not resolved_url.startswith("https://"):
        report["health_status"] = "BLOCKED"
        report["final_status"] = "BLOCKED"
        report["blocker"] = "BLOCKED: TIER2_WORKER_URL must use HTTPS."
        return _persist_probe_evidence(out_dir, report)

    # 1. Live /health?probe_gpu=true check
    try:
        h_code, h_json = _http_json(f"{resolved_url}/health?probe_gpu=true", method="GET", token=resolved_token, timeout_sec=90)
    except Exception as exc:
        report["health_status"] = "BLOCKED"
        report["blocker"] = f"BLOCKED: Failed to connect to worker /health ({exc.__class__.__name__}: {exc})."
        return _persist_probe_evidence(out_dir, report)

    if h_code != 200:
        report["health_status"] = "FAILED"
        report["blocker"] = f"FAILED: /health returned HTTP {h_code}."
        return _persist_probe_evidence(out_dir, report)

    budget = h_json.get("budget") or {}
    actual_spent = float(budget.get("actual_spent_inr", 0.0) or 0.0)
    report["actual_cost_inr"] = actual_spent
    if actual_spent > 0.0:
        report["health_status"] = "BLOCKED"
        report["blocker"] = f"BUDGET_CAP_VIOLATION: Worker reported spend ₹{actual_spent:.2f} > ₹0.00."
        return _persist_probe_evidence(out_dir, report)

    gpu = h_json.get("gpu") or {}
    gpu_ok = bool(gpu.get("gpu_available", False))
    report["gpu_verified"] = gpu_ok
    report["gpu_name"] = str(gpu.get("gpu_name", "NONE"))
    report["gpu_model"] = report["gpu_name"]
    report["vram_total_mb"] = int(gpu.get("vram_total_mb", 0) or 0)
    report["vram_free_mb"] = int(gpu.get("vram_free_mb", 0) or 0)
    report["deployment_diagnostics"] = h_json.get("deployment_diagnostics") or {}
    report["models_reported"] = [
        {"adapter_id": m.get("adapter_id"), "runtime_ready": bool(m.get("runtime_ready", False)), "license": m.get("license_name")}
        for m in (h_json.get("models") or [])
        if isinstance(m, dict)
    ]
    report["health_status"] = "PASS" if gpu_ok else "OWNER_SETUP_REQUIRED"

    if not gpu_ok:
        report["blocker"] = "OWNER_SETUP_REQUIRED: Worker /health reachable, but no live CUDA GPU detected."
        return _persist_probe_evidence(out_dir, report)

    # 2. Genuine Image Inference (FLUX.1-schnell)
    img_t0 = time.monotonic()
    img_code, img_job = _http_json(
        f"{resolved_url}/v1/generate/image",
        method="POST",
        token=resolved_token,
        body={
            "project_id": "tier323_acceptance",
            "user_id": "owner_bikash",
            "model_id": "flux_1_schnell",
            "estimated_cost_inr": 0.0,
            "payload": {
                "prompt": "Golden hour cinematic wide shot of Konark cliff observatory, anamorphic 35mm film grain",
                "width": 512,
                "height": 512,
                "num_inference_steps": 4,
            },
        },
        timeout_sec=180,
    )
    img_elapsed_ms = max(0, int(round((time.monotonic() - img_t0) * 1000.0)))
    img_job_id = img_job.get("job_id")
    if img_code == 200 and img_job.get("status") == "COMPLETED" and img_job_id:
        img_file = out_dir / f"tier323_gpu_image_{img_job_id}.png"
        dl_code, dl_err = _http_download(f"{resolved_url}/v1/jobs/{img_job_id}/result", resolved_token, img_file)
        if dl_code == 200:
            img_check = validate_image_file(img_file)
            report["image_acceptance"] = {
                "status": "PASS" if img_check.valid else "FAILED",
                "model_id": "flux_1_schnell",
                "job_id": img_job_id,
                "inference_time_ms": img_elapsed_ms,
                "inference_time_seconds": round(img_elapsed_ms / 1000.0, 3),
                "mime_type": img_check.mime_type,
                "width": img_check.width,
                "height": img_check.height,
                "sha256": img_check.sha256,
                "size_bytes": img_check.size_bytes,
                "file": str(img_file),
                "summary": img_check.summary,
            }
        else:
            report["image_acceptance"] = {
                "status": "FAILED",
                "model_id": "flux_1_schnell",
                "job_id": img_job_id,
                "inference_time_ms": img_elapsed_ms,
                "error": dl_err,
            }
    else:
        report["image_acceptance"] = {
            "status": "FAILED",
            "model_id": "flux_1_schnell",
            "http_code": img_code,
            "worker_status": img_job.get("status"),
            "inference_time_ms": img_elapsed_ms,
            "error": img_job.get("error_message") or img_job.get("detail") or "Image generation failed",
        }

    # 3. Genuine Short Cinematic Video Inference (honors preferred_video_model, e.g. wan_2_1_1_3b or ltx_video)
    selected_video_model = selected_pref
    vid_payload = {
        "model_id": selected_video_model,
        "prompt": "Golden hour slow anamorphic dolly shot over Konark cliff ocean waves at dawn",
        "camera_prompt": "Anamorphic 35mm slow dolly push-in",
        "motion_prompt": "Smooth cinematic motion with natural golden light",
        "duration_seconds": 4,
    }
    vid_t0 = time.monotonic()
    vid_code, vid_job = _http_json(
        f"{resolved_url}/v1/generate/video",
        method="POST",
        token=resolved_token,
        body={
            "project_id": "tier323_acceptance",
            "user_id": "owner_bikash",
            "model_id": selected_video_model,
            "estimated_cost_inr": 0.0,
            "payload": vid_payload,
        },
        timeout_sec=240,
    )
    if (vid_code != 200 or vid_job.get("status") != "COMPLETED") and vid_job.get("fallback_recommendation") == "wan_2_1_1_3b":
        selected_video_model = "wan_2_1_1_3b"
        vid_payload["model_id"] = selected_video_model
        vid_code, vid_job = _http_json(
            f"{resolved_url}/v1/generate/video",
            method="POST",
            token=resolved_token,
            body={
                "project_id": "tier323_acceptance",
                "user_id": "owner_bikash",
                "model_id": selected_video_model,
                "estimated_cost_inr": 0.0,
                "payload": vid_payload,
            },
            timeout_sec=240,
        )
    vid_elapsed_ms = max(0, int(round((time.monotonic() - vid_t0) * 1000.0)))

    vid_job_id = vid_job.get("job_id")
    if vid_code == 200 and vid_job.get("status") == "COMPLETED" and vid_job_id:
        vid_file = out_dir / f"tier323_gpu_video_{vid_job_id}.mp4"
        dl_code, dl_err = _http_download(f"{resolved_url}/v1/jobs/{vid_job_id}/result", resolved_token, vid_file)
        if dl_code == 200:
            vid_check = validate_mp4_file(vid_file)
            report["video_acceptance"] = {
                "status": "PASS" if vid_check.valid else "FAILED",
                "model_id": selected_video_model,
                "job_id": vid_job_id,
                "inference_time_ms": vid_elapsed_ms,
                "inference_time_seconds": round(vid_elapsed_ms / 1000.0, 3),
                "mime_type": vid_check.mime_type,
                "width": vid_check.width,
                "height": vid_check.height,
                "duration_seconds": vid_check.duration_seconds,
                "codec_summary": vid_check.codec_summary,
                "sha256": vid_check.sha256,
                "size_bytes": vid_check.size_bytes,
                "file": str(vid_file),
                "summary": vid_check.summary,
            }
        else:
            report["video_acceptance"] = {
                "status": "FAILED",
                "model_id": selected_video_model,
                "job_id": vid_job_id,
                "inference_time_ms": vid_elapsed_ms,
                "error": dl_err,
            }
    else:
        report["video_acceptance"] = {
            "status": "FAILED",
            "model_id": selected_video_model,
            "http_code": vid_code,
            "worker_status": vid_job.get("status"),
            "inference_time_ms": vid_elapsed_ms,
            "error": vid_job.get("error_message") or vid_job.get("detail") or "Video generation failed",
        }

    # 3b. Genuine Neural TTS Voice Inference (Kokoro-82M)
    voice_t0 = time.monotonic()
    voice_code, voice_job = _http_json(
        f"{resolved_url}/v1/generate/voice",
        method="POST",
        token=resolved_token,
        body={
            "project_id": "tier323_acceptance",
            "user_id": "owner_bikash",
            "model_id": "kokoro_tts",
            "estimated_cost_inr": 0.0,
            "payload": {
                "text": "Welcome to Adya First Dawn, a cinematic short film.",
                "language": "en",
                "voice_profile": "af_heart",
            },
        },
        timeout_sec=120,
    )
    voice_elapsed_ms = max(0, int(round((time.monotonic() - voice_t0) * 1000.0)))
    voice_job_id = voice_job.get("job_id")
    if voice_code == 200 and voice_job.get("status") == "COMPLETED" and voice_job_id:
        voice_file = out_dir / f"tier323_gpu_voice_{voice_job_id}.wav"
        dl_code, dl_err = _http_download(f"{resolved_url}/v1/jobs/{voice_job_id}/result", resolved_token, voice_file)
        if dl_code == 200:
            wav_check = validate_wav_file(voice_file)
            report["voice_acceptance"] = {
                "status": "PASS" if wav_check.valid else "FAILED",
                "model_id": "kokoro_tts",
                "job_id": voice_job_id,
                "inference_time_ms": voice_elapsed_ms,
                "inference_time_seconds": round(voice_elapsed_ms / 1000.0, 3),
                "mime_type": wav_check.mime_type,
                "sha256": wav_check.sha256,
                "size_bytes": wav_check.size_bytes,
                "file": str(voice_file),
                "summary": wav_check.summary,
            }
        else:
            report["voice_acceptance"] = {
                "status": "FAILED",
                "model_id": "kokoro_tts",
                "job_id": voice_job_id,
                "inference_time_ms": voice_elapsed_ms,
                "error": dl_err,
            }
    elif voice_code == 404 or voice_job.get("status") == "GPU_UNAVAILABLE":
        report["voice_acceptance"] = {
            "status": "OWNER_SETUP_REQUIRED",
            "model_id": "kokoro_tts",
            "http_code": voice_code,
            "worker_status": voice_job.get("status"),
            "inference_time_ms": voice_elapsed_ms,
            "error": voice_job.get("error_message") or voice_job.get("detail") or "Kokoro TTS unavailable on worker.",
        }
    else:
        report["voice_acceptance"] = {
            "status": "FAILED",
            "model_id": "kokoro_tts",
            "http_code": voice_code,
            "worker_status": voice_job.get("status"),
            "inference_time_ms": voice_elapsed_ms,
            "error": voice_job.get("error_message") or voice_job.get("detail") or "Voice generation failed",
        }

    # 4. PaAbXstreem Live OTT HLS/DASH & Signed Playback Token Contract Check (when worker returns output_file_path)
    worker_mp4_path = vid_job.get("output_file_path")
    if report["video_acceptance"].get("status") == "PASS" and isinstance(worker_mp4_path, str) and worker_mp4_path.strip():
        ott_cid = f"ott_{vid_job_id}"
        pkg_code, pkg_json = _http_json(
            f"{resolved_url}/v1/ott/package-hls",
            method="POST",
            token=resolved_token,
            body={"content_id": ott_cid, "source_mp4_path": worker_mp4_path},
            timeout_sec=180,
        )
        tok_code, tok_json = _http_json(
            f"{resolved_url}/v1/ott/playback-token",
            method="POST",
            token=resolved_token,
            body={"content_id": ott_cid, "user_id": "owner_bikash", "ttl_seconds": 3600},
            timeout_sec=60,
        )
        hls_rel = pkg_json.get("hls_manifest_url")
        hls_valid = False
        if pkg_code == 200 and pkg_json.get("packaged") and isinstance(hls_rel, str) and hls_rel.startswith("/"):
            m_code, m_body = _http_text(f"{resolved_url}{hls_rel}", resolved_token)
            hls_valid = (m_code == 200) and ("#EXTM3U" in m_body)
        issued_token = tok_json.get("playback_token") or ""
        tok_valid = (tok_code == 200) and ("." in str(issued_token)) and len(str(issued_token)) >= 20
        report["ott_acceptance"] = {
            "status": "PASS" if (hls_valid and tok_valid) else "FAILED",
            "packaged": bool(pkg_json.get("packaged", False)),
            "honest_status": pkg_json.get("honest_status"),
            "hls_manifest_url": hls_rel,
            "dash_manifest_url": pkg_json.get("dash_manifest_url"),
            "hls_m3u8_verified": hls_valid,
            "playback_token_issued": tok_valid,
            "token_expires_at": tok_json.get("expires_at"),
        }
    elif report["video_acceptance"].get("status") == "PASS":
        report["ott_acceptance"] = {
            "status": "SKIPPED_NO_WORKER_MP4_PATH",
            "message": "Video accepted locally; worker response omitted output_file_path for live HLS packaging.",
        }
    else:
        report["ott_acceptance"] = {
            "status": "BLOCKED",
            "message": "Video inference did not pass; OTT HLS packaging blocked.",
        }

    # 5. Unified cryptographic model provenance log for every generated artifact
    img_prompt_hash = _sha256_text("Golden hour cinematic wide shot of Konark cliff observatory, anamorphic 35mm film grain")
    vid_prompt_hash = _sha256_text("Golden hour slow anamorphic dolly shot over Konark cliff ocean waves at dawn")
    voice_prompt_hash = _sha256_text("Welcome to Adya First Dawn, a cinematic short film.")
    prompt_hashes = {"image": img_prompt_hash, "video": vid_prompt_hash, "voice": voice_prompt_hash}
    model_registry = {
        "flux_1_schnell": ("black-forest-labs/FLUX.1-schnell", "main", "Apache-2.0"),
        "ltx_video": ("Lightricks/LTX-Video", "main", "LTXV Open Weights License"),
        "wan_2_1_1_3b": ("Wan-AI/Wan2.1-T2V-1.3B-Diffusers", "main", "Apache-2.0"),
        "kokoro_tts": ("hexgrad/Kokoro-82M", "main", "Apache-2.0"),
    }
    provider_label = "huggingface_spaces_zerogpu" if ".hf.space" in resolved_url else "https_tier2_worker"
    provenance = []
    for stage, section in (
        ("image", report["image_acceptance"]),
        ("video", report["video_acceptance"]),
        ("voice", report["voice_acceptance"]),
    ):
        mid = section.get("model_id")
        if mid:
            hf_repo, rev, lic = model_registry.get(mid, (mid, "unknown", "unknown"))
            decode_info: Dict[str, Any] = {}
            out_file = section.get("file")
            if stage in ("video", "voice") and out_file and Path(out_file).exists():
                decode_info = _verify_media_decode(Path(out_file))
                section["decode_verification"] = decode_info
            provenance.append({
                "stage": stage,
                "model_id": mid,
                "hf_repo": hf_repo,
                "model_revision": rev,
                "license": lic,
                "inference_provider": provider_label,
                "job_id": section.get("job_id"),
                "timestamp_utc": _utc_now_iso(),
                "status": section.get("status"),
                "input_prompt_hash": prompt_hashes.get(stage),
                "sha256": section.get("sha256"),
                "size_bytes": section.get("size_bytes", 0),
                "gpu_model": report["gpu_model"],
                "vram_total_mb": report["vram_total_mb"],
                "inference_time_ms": section.get("inference_time_ms", 0),
                "decode_status": decode_info.get("decode_status"),
                "error_message": section.get("error"),
                "cost_inr": 0.0,
            })
    report["model_provenance"] = provenance

    # Detect concrete model loading / auth / OOM / dependency errors without ever exposing secrets
    err_tokens = ("401", "403", "gated", "out of memory", "cuda", "importerror", "modulenotfound", "espeak", "not installed", "failed")
    detected_errors = []
    for stage, sec in (
        ("image", report["image_acceptance"]),
        ("video", report["video_acceptance"]),
        ("voice", report["voice_acceptance"]),
    ):
        err_msg = str(sec.get("error") or "").strip()
        if err_msg and any(tok in err_msg.lower() for tok in err_tokens):
            detected_errors.append(f"{stage}:{sec.get('model_id')}: {err_msg[:200]}")
    for m in report.get("models_reported") or []:
        if isinstance(m, dict) and not m.get("runtime_ready"):
            detail = str(m.get("detail") or m.get("adapter_id") or "")
            if detail and any(tok in detail.lower() for tok in ("not installed", "401", "403", "gated", "oom", "failed")):
                detected_errors.append(f"health:{m.get('adapter_id')}: {detail[:180]}")
    report["model_loading_errors"] = detected_errors

    report["live_gpu_acceptance_passed"] = (
        report["gpu_verified"]
        and report["actual_cost_inr"] == 0.0
        and report["image_acceptance"].get("status") == "PASS"
        and report["video_acceptance"].get("status") == "PASS"
    )
    report["full_phase2_ai_assets_ready"] = (
        report["live_gpu_acceptance_passed"]
        and report["voice_acceptance"].get("status") == "PASS"
    )
    if report["live_gpu_acceptance_passed"]:
        report["final_status"] = "GPU_LIVE_VERIFIED"
    elif report["gpu_verified"]:
        report["final_status"] = "INFERENCE_FAILED"
    elif report["health_status"] == "BLOCKED":
        report["final_status"] = "BLOCKED"
    else:
        report["final_status"] = "OWNER_SETUP_REQUIRED"
    if not report["live_gpu_acceptance_passed"] and not report["blocker"]:
        report["blocker"] = "Live GPU image or video inference did not pass binary validation."

    out_dir.mkdir(parents=True, exist_ok=True)
    evidence_path = out_dir / "tier323_live_gpu_evidence.json"
    evidence_path.write_text(json.dumps(report, indent=2), encoding="utf-8")
    report["evidence_json_path"] = str(evidence_path)
    return report


if __name__ == "__main__":  # pragma: no cover
    import argparse

    parser = argparse.ArgumentParser(description="Run real Tier 2 / ZeroGPU live acceptance probe (₹0.00 cap).")
    parser.add_argument(
        "--video-model",
        choices=["ltx_video", "wan_2_1_1_3b"],
        default=os.environ.get("TIER2_ACCEPTANCE_VIDEO_MODEL", "wan_2_1_1_3b"),
        help="Video diffusion model to verify (default: wan_2_1_1_3b for Mission 69 Phase 2).",
    )
    parser.add_argument(
        "--output-dir",
        default=str(ROOT.parent / "acceptance_evidence" / "mission69"),
        help="Directory to save tier323_live_gpu_evidence.json and verified outputs.",
    )
    args = parser.parse_args()
    result = run_live_gpu_acceptance(
        output_dir=Path(args.output_dir),
        preferred_video_model=args.video_model,
    )
    print(json.dumps(result, indent=2))
    sys.exit(0 if result.get("live_gpu_acceptance_passed") else 2)
