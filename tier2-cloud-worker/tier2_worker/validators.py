"""Strict forensic binary media validators (PNG/JPEG, ISO BMFF MP4 codec/duration, PCM WAV duration) & Consent Guard."""

from __future__ import annotations

import hashlib
import struct
from dataclasses import asdict, dataclass
from pathlib import Path
from typing import Any, Dict, Optional, Tuple


PNG_MAGIC = b"\x89PNG\r\n\x1a\n"
JPEG_MAGIC = b"\xff\xd8\xff"


@dataclass(frozen=True)
class BinaryValidationResult:
    valid: bool
    mime_type: str
    size_bytes: int
    sha256: str
    summary: str
    width: Optional[int] = None
    height: Optional[int] = None
    duration_seconds: Optional[float] = None
    codec_summary: Optional[str] = None
    sample_rate_hz: Optional[int] = None
    channels: Optional[int] = None

    def to_dict(self) -> Dict[str, Any]:
        return asdict(self)


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(65536), b""):
            digest.update(chunk)
    return digest.hexdigest()


def validate_image_file(path: Path, min_bytes: int = 64) -> BinaryValidationResult:
    if not path.exists() or not path.is_file():
        return BinaryValidationResult(False, "application/octet-stream", 0, "", "Image file does not exist.")
    data = path.read_bytes()
    size = len(data)
    if size < min_bytes:
        return BinaryValidationResult(False, "application/octet-stream", size, "", f"Image too small ({size} bytes).")

    digest = hashlib.sha256(data).hexdigest()
    if data.startswith(PNG_MAGIC) and size >= 24 and data[12:16] == b"IHDR":
        width, height = struct.unpack(">II", data[16:24])
        if width > 0 and height > 0:
            return BinaryValidationResult(
                valid=True,
                mime_type="image/png",
                size_bytes=size,
                sha256=digest,
                summary=f"Valid PNG ({width}x{height}, {size} bytes).",
                width=width,
                height=height,
                codec_summary="PNG",
            )
        return BinaryValidationResult(False, "image/png", size, digest, "Corrupt PNG dimensions.")

    if data.startswith(JPEG_MAGIC) and data.endswith(b"\xff\xd9"):
        return BinaryValidationResult(
            valid=True,
            mime_type="image/jpeg",
            size_bytes=size,
            sha256=digest,
            summary=f"Valid JPEG ({size} bytes).",
            codec_summary="JPEG",
        )

    return BinaryValidationResult(False, "application/octet-stream", size, digest, "Invalid image header (expected PNG or JPEG).")


def _parse_mp4_mvhd_duration(data: bytes) -> Optional[float]:
    idx = data.find(b"mvhd")
    if idx < 0 or idx + 24 > len(data):
        return None
    version = data[idx + 4]
    try:
        if version == 0 and idx + 24 <= len(data):
            timescale, duration = struct.unpack(">II", data[idx + 16 : idx + 24])
            if timescale > 0:
                return round(duration / float(timescale), 3)
        elif version == 1 and idx + 36 <= len(data):
            timescale, duration = struct.unpack(">IQ", data[idx + 24 : idx + 36])
            if timescale > 0:
                return round(duration / float(timescale), 3)
    except struct.error:
        return None
    return None


def _parse_mp4_tkhd_dimensions(data: bytes) -> Tuple[Optional[int], Optional[int]]:
    """Extracts display width & height (16.16 fixed-point) from ISO-BMFF tkhd track header boxes."""
    search_from = 0
    while True:
        idx = data.find(b"tkhd", search_from)
        if idx < 0:
            break
        if idx + 84 <= len(data):
            version = data[idx + 4]
            try:
                if version == 0 and idx + 88 <= len(data):
                    raw_w, raw_h = struct.unpack(">II", data[idx + 80 : idx + 88])
                    w, h = raw_w >> 16, raw_h >> 16
                    if 64 <= w <= 8192 and 64 <= h <= 8192:
                        return w, h
                elif version == 1 and idx + 100 <= len(data):
                    raw_w, raw_h = struct.unpack(">II", data[idx + 92 : idx + 100])
                    w, h = raw_w >> 16, raw_h >> 16
                    if 64 <= w <= 8192 and 64 <= h <= 8192:
                        return w, h
            except struct.error:
                pass
        search_from = idx + 4
    return None, None


def validate_mp4_file(path: Path, min_bytes: int = 512) -> BinaryValidationResult:
    if not path.exists() or not path.is_file():
        return BinaryValidationResult(False, "video/mp4", 0, "", "MP4 file does not exist.")
    data = path.read_bytes()
    size = len(data)
    if size < min_bytes:
        return BinaryValidationResult(False, "video/mp4", size, "", f"MP4 rejected: file too small ({size} bytes < {min_bytes}).")
    if len(data) < 12 or data[4:8] != b"ftyp":
        return BinaryValidationResult(False, "video/mp4", size, "", "MP4 rejected: missing ISO BMFF 'ftyp' box.")
    brand = data[8:12].decode("ascii", errors="replace")
    codecs = []
    if b"avc1" in data or b"avcC" in data:
        codecs.append("H.264/avc1")
    if b"hvc1" in data or b"hev1" in data:
        codecs.append("H.265/HEVC")
    if b"mp4a" in data:
        codecs.append("AAC/mp4a")
    codec_summary = ", ".join(codecs) if codecs else f"ISO-BMFF({brand})"
    duration_sec = _parse_mp4_mvhd_duration(data)
    width, height = _parse_mp4_tkhd_dimensions(data)
    digest = hashlib.sha256(data).hexdigest()
    dim_str = f", {width}x{height}" if width and height else ""
    dur_str = f", duration={duration_sec}s" if duration_sec is not None else ""
    return BinaryValidationResult(
        valid=True,
        mime_type="video/mp4",
        size_bytes=size,
        sha256=digest,
        summary=f"Valid ISO MP4 (ftyp={brand}, codecs={codec_summary}{dim_str}{dur_str}, {size} bytes).",
        width=width,
        height=height,
        duration_seconds=duration_sec,
        codec_summary=codec_summary,
    )


def validate_wav_file(path: Path, min_bytes: int = 44) -> BinaryValidationResult:
    if not path.exists() or not path.is_file():
        return BinaryValidationResult(False, "audio/wav", 0, "", "WAV file does not exist.")
    data = path.read_bytes()
    size = len(data)
    if size < min_bytes:
        return BinaryValidationResult(False, "audio/wav", size, "", f"WAV rejected: file too small ({size} bytes).")
    if data[0:4] != b"RIFF" or data[8:12] != b"WAVE":
        return BinaryValidationResult(False, "audio/wav", size, "", "WAV rejected: missing RIFF/WAVE header.")
    channels = struct.unpack("<H", data[22:24])[0] if size >= 24 else 0
    sample_rate = struct.unpack("<I", data[24:28])[0] if size >= 28 else 0
    byte_rate = struct.unpack("<I", data[28:32])[0] if size >= 32 else 0
    if sample_rate <= 0 or channels <= 0:
        return BinaryValidationResult(False, "audio/wav", size, "", "WAV rejected: invalid sample rate or channel count.")
    data_idx = data.find(b"data")
    data_size = struct.unpack("<I", data[data_idx + 4 : data_idx + 8])[0] if (data_idx >= 0 and data_idx + 8 <= size) else max(0, size - 44)
    duration_sec = round(data_size / float(byte_rate), 3) if byte_rate > 0 else None
    digest = hashlib.sha256(data).hexdigest()
    dur_str = f", duration={duration_sec}s" if duration_sec is not None else ""
    return BinaryValidationResult(
        valid=True,
        mime_type="audio/wav",
        size_bytes=size,
        sha256=digest,
        summary=f"Valid PCM WAV ({sample_rate}Hz, {channels}ch{dur_str}, {size} bytes).",
        duration_seconds=duration_sec,
        codec_summary="PCM_WAV",
        sample_rate_hz=sample_rate,
        channels=channels,
    )


def verify_lipsync_consent(payload: Dict[str, Any]) -> Tuple[bool, str]:
    """Enforces mandatory real-person likeness & voice consent before MuseTalk runs."""
    is_real_person = bool(payload.get("is_real_person_likeness", True))
    likeness_consent = bool(payload.get("likeness_consent_verified", False))
    voice_consent = bool(payload.get("voice_consent_verified", False))
    consent_reference_id = str(payload.get("consent_reference_id", "")).strip()

    if is_real_person:
        if not likeness_consent or not voice_consent or not consent_reference_id:
            return (
                False,
                "CONSENT_REQUIRED: MuseTalk lip-sync requires explicit likeness_consent_verified=true, "
                "voice_consent_verified=true, and a non-empty consent_reference_id for any real-person likeness.",
            )
    return True, "Consent verification passed."
