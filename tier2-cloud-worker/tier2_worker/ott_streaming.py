"""Real OTT HLS/DASH Packaging & Signed Playback Token Engine for BIKASH AI STUDIO."""

from __future__ import annotations

import base64
import hashlib
import hmac
import json
import os
import re
import secrets
import shutil
import subprocess
import time
from pathlib import Path
from typing import Any, Dict, Optional

_EPHEMERAL_FALLBACK_SECRET = secrets.token_hex(32)


def sanitize_identifier(raw: str) -> str:
    cleaned = re.sub(r"[^a-zA-Z0-9._-]", "_", raw.strip())
    if not cleaned or cleaned in {".", ".."} or ".." in cleaned:
        raise ValueError("Invalid content identifier.")
    return cleaned


def resolve_signing_secret(explicit_secret: Optional[str] = None) -> str:
    if explicit_secret and explicit_secret.strip():
        return explicit_secret.strip()
    env_secret = os.environ.get("TIER2_OTT_TOKEN_SECRET", "").strip()
    if env_secret:
        return env_secret
    worker_tokens = os.environ.get("TIER2_WORKER_AUTH_TOKENS", "").strip()
    if worker_tokens:
        first = worker_tokens.split(",")[0].strip()
        if first:
            return first
    return _EPHEMERAL_FALLBACK_SECRET


def validate_source_mp4(mp4_path: Path) -> Optional[str]:
    if not mp4_path.exists() or not mp4_path.is_file():
        return f"Source MP4 missing on worker host: {mp4_path}"
    size = mp4_path.stat().st_size
    if size < 512:
        return f"Source MP4 too small ({size} bytes < 512 bytes)."
    with mp4_path.open("rb") as fh:
        header = fh.read(16)
    if len(header) < 8 or header[4:8] != b"ftyp":
        return "Invalid ISO BMFF MP4 header (missing ftyp box)."
    return None


def package_hls_dash(
    content_id: str,
    source_mp4_path: str,
    output_root: Path,
) -> Dict[str, Any]:
    safe_id = sanitize_identifier(content_id)
    src = Path(source_mp4_path).expanduser()
    mp4_err = validate_source_mp4(src)
    if mp4_err:
        return {
            "content_id": safe_id,
            "packaged": False,
            "hls_manifest_url": None,
            "dash_manifest_url": None,
            "honest_status": "INVALID_SOURCE_MP4",
            "message": mp4_err,
        }

    ffmpeg_bin = shutil.which("ffmpeg")
    if not ffmpeg_bin:
        return {
            "content_id": safe_id,
            "packaged": False,
            "hls_manifest_url": None,
            "dash_manifest_url": None,
            "honest_status": "FFMPEG_UNAVAILABLE",
            "message": "Server-side ffmpeg is not installed on this host; cannot fabricate HLS/DASH manifests.",
        }

    target_dir = (output_root.resolve() / safe_id).resolve()
    target_dir.relative_to(output_root.resolve())
    target_dir.mkdir(parents=True, exist_ok=True)

    hls_playlist = target_dir / "stream.m3u8"
    hls_segment_pattern = target_dir / "seg_%03d.ts"
    dash_manifest = target_dir / "manifest.mpd"

    hls_cmd = [
        ffmpeg_bin, "-y", "-i", str(src),
        "-c:v", "copy", "-c:a", "copy",
        "-hls_time", "4", "-hls_list_size", "0",
        "-hls_segment_filename", str(hls_segment_pattern),
        str(hls_playlist),
    ]
    dash_cmd = [
        ffmpeg_bin, "-y", "-i", str(src),
        "-c", "copy", "-f", "dash",
        str(dash_manifest),
    ]

    hls_proc = subprocess.run(hls_cmd, capture_output=True, text=True, timeout=180)
    if hls_proc.returncode != 0 or not hls_playlist.exists():
        return {
            "content_id": safe_id,
            "packaged": False,
            "hls_manifest_url": None,
            "dash_manifest_url": None,
            "honest_status": "TRANSCODE_FAILED",
            "message": f"ffmpeg HLS packaging failed: {hls_proc.stderr[-300:]}",
        }

    dash_proc = subprocess.run(dash_cmd, capture_output=True, text=True, timeout=180)
    dash_url = f"/v1/ott/manifests/{safe_id}/manifest.mpd" if (dash_proc.returncode == 0 and dash_manifest.exists()) else None

    return {
        "content_id": safe_id,
        "packaged": True,
        "hls_manifest_url": f"/v1/ott/manifests/{safe_id}/stream.m3u8",
        "dash_manifest_url": dash_url,
        "honest_status": "HLS_DASH_PACKAGED",
        "message": "Packaged verified MP4 into real HLS" + (" + DASH manifests." if dash_url else " manifest."),
    }


def mint_playback_token(
    content_id: str,
    user_id: str,
    ttl_seconds: int = 3600,
    signing_secret: Optional[str] = None,
    now_epoch: Optional[int] = None,
) -> Dict[str, Any]:
    safe_id = sanitize_identifier(content_id)
    safe_user = sanitize_identifier(user_id)
    issued_at = int(now_epoch if now_epoch is not None else time.time())
    clamped_ttl = max(60, min(int(ttl_seconds), 86_400))
    expires_at = issued_at + clamped_ttl

    claims = {
        "cid": safe_id,
        "uid": safe_user,
        "iat": issued_at,
        "exp": expires_at,
    }
    payload_bytes = json.dumps(claims, separators=(",", ":"), sort_keys=True).encode("utf-8")
    payload_b64 = base64.urlsafe_b64encode(payload_bytes).decode("ascii").rstrip("=")
    secret = resolve_signing_secret(signing_secret).encode("utf-8")
    sig_hex = hmac.new(secret, payload_b64.encode("ascii"), hashlib.sha256).hexdigest()
    token = f"{payload_b64}.{sig_hex}"

    return {
        "content_id": safe_id,
        "user_id": safe_user,
        "expires_at": expires_at,
        "playback_token": token,
        "honest_status": "TOKEN_ISSUED",
        "message": f"Issued HMAC-SHA256 OTT playback token valid for {clamped_ttl}s.",
    }


def verify_playback_token(
    token: str,
    expected_content_id: str,
    signing_secret: Optional[str] = None,
    now_epoch: Optional[int] = None,
) -> bool:
    try:
        parts = token.strip().split(".")
        if len(parts) != 2:
            return False
        payload_b64, provided_sig = parts
        secret = resolve_signing_secret(signing_secret).encode("utf-8")
        expected_sig = hmac.new(secret, payload_b64.encode("ascii"), hashlib.sha256).hexdigest()
        if not hmac.compare_digest(provided_sig, expected_sig):
            return False
        padded = payload_b64 + "=" * (-len(payload_b64) % 4)
        claims = json.loads(base64.urlsafe_b64decode(padded.encode("ascii")).decode("utf-8"))
        if claims.get("cid") != sanitize_identifier(expected_content_id):
            return False
        current = int(now_epoch if now_epoch is not None else time.time())
        if int(claims.get("exp", 0)) < current:
            return False
        return True
    except Exception:
        return False


_OTT_MIME_TYPES = {
    ".m3u8": "application/vnd.apple.mpegurl",
    ".mpd": "application/dash+xml",
    ".ts": "video/mp2t",
    ".m4s": "video/iso.segment",
    ".mp4": "video/mp4",
    ".vtt": "text/vtt",
}


def resolve_ott_media_type(filename: str) -> str:
    ext = Path(filename.strip()).suffix.lower()
    return _OTT_MIME_TYPES.get(ext, "application/octet-stream")

