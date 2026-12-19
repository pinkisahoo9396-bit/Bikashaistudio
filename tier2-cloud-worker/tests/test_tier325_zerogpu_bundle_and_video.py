"""Tier 3.2.5 Verification: HF ZeroGPU Bundle Parity, MP4 tkhd Dimension Parser & Live Probe E2E."""

from __future__ import annotations

import json
import os
import struct
import sys
import tempfile
import threading
import unittest
import zipfile
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path

WORKER_ROOT = Path(__file__).resolve().parents[1]
REPO_ROOT = WORKER_ROOT.parent
if str(WORKER_ROOT) not in sys.path:
    sys.path.insert(0, str(WORKER_ROOT))

from deploy.live_gpu_acceptance_probe import run_live_gpu_acceptance  # noqa: E402
from tier2_worker.model_adapters import OpenSourceVideoAdapter, _resolve_video_dimensions  # noqa: E402
from tier2_worker.validators import validate_mp4_file  # noqa: E402


def _build_synthetic_tkhd_avc_mp4(width: int = 704, height: int = 480, duration_ms: int = 4000, version: int = 0) -> bytes:
    """Constructs a standards-compliant ISO-BMFF byte header containing ftyp, mvhd, tkhd (16.16 dims), avc1, mp4a."""
    ftyp = b"\x00\x00\x00\x18ftypisom\x00\x00\x02\x00isomavc1"
    if version == 0:
        mvhd_body = struct.pack(">BBBBIIII", 0, 0, 0, 0, 0, 0, 1000, duration_ms) + (b"\x00" * 76)
        tkhd_body = (
            struct.pack(">BBBB", 0, 0, 0, 3)
            + (b"\x00" * 72)
            + struct.pack(">II", width << 16, height << 16)
        )
    else:
        mvhd_body = struct.pack(">BBBBQQIQ", 1, 0, 0, 0, 0, 0, 1000, duration_ms) + (b"\x00" * 76)
        tkhd_body = (
            struct.pack(">BBBB", 1, 0, 0, 3)
            + (b"\x00" * 84)
            + struct.pack(">II", width << 16, height << 16)
        )
    mvhd = struct.pack(">I", 8 + len(mvhd_body)) + b"mvhd" + mvhd_body
    tkhd = struct.pack(">I", 8 + len(tkhd_body)) + b"tkhd" + tkhd_body
    codec_markers = b"\x00\x00\x00\x10avc1\x00\x00\x00\x00\x00\x00\x00\x10mp4a\x00\x00\x00\x00"
    moov_payload = mvhd + tkhd + codec_markers
    moov = struct.pack(">I", 8 + len(moov_payload)) + b"moov" + moov_payload
    mdat_pad = b"\x00" * 512
    return ftyp + moov + mdat_pad


def _build_valid_png(width: int = 512, height: int = 512) -> bytes:
    return (
        b"\x89PNG\r\n\x1a\n"
        + struct.pack(">I", 13)
        + b"IHDR"
        + struct.pack(">IIBBBBB", width, height, 8, 2, 0, 0, 0)
        + b"\x00\x00\x00\x00"
        + (b"\x00" * 64)
    )


def _build_valid_wav(sample_rate: int = 24000, frames: int = 240) -> bytes:
    data = b"\x00\x00" * frames
    byte_rate = sample_rate * 2
    return (
        b"RIFF"
        + struct.pack("<I", 36 + len(data))
        + b"WAVEfmt "
        + struct.pack("<IHHIIHH", 16, 1, 1, sample_rate, byte_rate, 2, 16)
        + b"data"
        + struct.pack("<I", len(data))
        + data
    )


class TestTier325ZeroGpuBundleAndVideo(unittest.TestCase):
    def test_mp4_validator_parses_tkhd_v0_and_v1_dimensions_duration_and_codecs(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            v0_path = Path(tmp) / "ltx_v0.mp4"
            v0_path.write_bytes(_build_synthetic_tkhd_avc_mp4(704, 480, 4500, version=0))
            res0 = validate_mp4_file(v0_path)
            self.assertTrue(res0.valid)
            self.assertEqual(res0.width, 704)
            self.assertEqual(res0.height, 480)
            self.assertAlmostEqual(res0.duration_seconds or 0.0, 4.5, places=2)
            self.assertIn("H.264/avc1", res0.codec_summary or "")
            self.assertIn("AAC/mp4a", res0.codec_summary or "")
            self.assertIn("704x480", res0.summary)

            v1_path = Path(tmp) / "wan_v1.mp4"
            v1_path.write_bytes(_build_synthetic_tkhd_avc_mp4(832, 480, 5000, version=1))
            res1 = validate_mp4_file(v1_path)
            self.assertTrue(res1.valid)
            self.assertEqual(res1.width, 832)
            self.assertEqual(res1.height, 480)
            self.assertAlmostEqual(res1.duration_seconds or 0.0, 5.0, places=2)

    def test_video_adapter_licensing_vram_and_dimension_multiples(self) -> None:
        adapter = OpenSourceVideoAdapter()
        ltx_spec = adapter.MODEL_SPECS["ltx_video"]
        wan_spec = adapter.MODEL_SPECS["wan_2_1_1_3b"]

        self.assertIn("LTXV", ltx_spec["license"])
        self.assertNotEqual(ltx_spec["license"], "Apache-2.0")
        self.assertEqual(ltx_spec["min_vram_mb"], 12000)

        self.assertEqual(wan_spec["license"], "Apache-2.0")
        self.assertEqual(wan_spec["min_vram_mb"], 10000)
        self.assertFalse(wan_spec["supports_i2v"])
        self.assertTrue(ltx_spec["supports_i2v"])

        for ratio in ("16:9", "9:16", "1:1"):
            lw, lh = _resolve_video_dimensions("ltx_video", ratio)
            self.assertEqual(lw % 32, 0)
            self.assertEqual(lh % 32, 0)
            ww, wh = _resolve_video_dimensions("wan_2_1_1_3b", ratio)
            self.assertEqual(ww % 16, 0)
            self.assertEqual(wh % 16, 0)

    def test_hf_zerogpu_space_files_and_bundle_zip_integrity_and_parity(self) -> None:
        readme_text = (WORKER_ROOT / "deploy" / "HF_SPACE_README.md").read_text(encoding="utf-8")
        reqs_text = (WORKER_ROOT / "deploy" / "requirements-hf-zerogpu.txt").read_text(encoding="utf-8")
        app_text = (WORKER_ROOT / "deploy" / "hf_zerogpu_app.py").read_text(encoding="utf-8")

        self.assertIn('sdk_version: "5.9.1"', readme_text)
        self.assertIn("gradio>=5.9.1,<6.0.0", reqs_text)
        self.assertIn("torchvision>=0.19.0", reqs_text)
        self.assertIn("peft>=0.13.0", reqs_text)
        self.assertIn("ftfy>=6.2.0", reqs_text)
        self.assertIn("safetensors>=0.4.5", reqs_text)
        self.assertIn("protobuf>=4.25.0", reqs_text)
        self.assertIn("einops>=0.8.0", reqs_text)
        self.assertIn("kokoro>=0.9.2", reqs_text)
        self.assertIn("misaki[en]>=0.9.2", reqs_text)
        self.assertIn("TIER2_WORKER_URL", readme_text)
        self.assertIn("live_gpu_acceptance_probe.py", readme_text)
        self.assertIn("/tmp/hf_cache", app_text)
        self.assertIn("demo.queue(", app_text)

        pkgs_text = (WORKER_ROOT / "deploy" / "packages.txt").read_text(encoding="utf-8")
        self.assertIn("espeak-ng", pkgs_text)

        bundle_zip = REPO_ROOT / "BIKASH_TIER2_HF_ZEROGPU_SPACE_BUNDLE.zip"
        self.assertTrue(bundle_zip.exists(), f"Missing {bundle_zip}")
        with zipfile.ZipFile(bundle_zip, "r") as zf:
            corrupted = zf.testzip()
            self.assertIsNone(corrupted, f"Corrupted zip entry: {corrupted}")
            names = set(zf.namelist())
            for expected in (
                "README.md",
                "requirements.txt",
                "packages.txt",
                "app.py",
                "Dockerfile",
                "deploy/hf_zerogpu_app.py",
                "deploy/requirements-hf-zerogpu.txt",
                "deploy/packages.txt",
                "deploy/HF_SPACE_README.md",
                "tier2_worker/model_adapters.py",
                "tier2_worker/validators.py",
            ):
                self.assertIn(expected, names, f"Missing {expected} inside bundle zip")
            self.assertEqual(zf.read("README.md").decode("utf-8"), readme_text)
            self.assertEqual(zf.read("requirements.txt").decode("utf-8"), reqs_text)
            self.assertEqual(zf.read("packages.txt").decode("utf-8"), pkgs_text)

    def test_live_gpu_acceptance_probe_against_local_http_contract_verifies_sha256_and_tkhd(self) -> None:
        token = "local_test_token_bikash_32_chars_ok"
        png_bytes = _build_valid_png(512, 512)
        mp4_bytes = _build_synthetic_tkhd_avc_mp4(704, 480, 4000, version=0)
        wav_bytes = _build_valid_wav(24000, 240)

        class Handler(BaseHTTPRequestHandler):
            def log_message(self, format, *args):  # noqa: A002
                pass

            def do_GET(self):  # noqa: N802
                if self.headers.get("Authorization") != f"Bearer {token}":
                    self.send_response(401)
                    self.end_headers()
                    return
                if self.path.startswith("/health"):
                    payload = json.dumps({
                        "status": "HEALTHY",
                        "auth_configured": True,
                        "gpu": {"gpu_available": True, "gpu_name": "NVIDIA A10G (Contract Test)", "vram_total_mb": 24576, "vram_free_mb": 24000},
                        "budget": {"budget_cap_inr": 0.0, "actual_spent_inr": 0.0},
                    }).encode("utf-8")
                    self.send_response(200)
                    self.send_header("Content-Type", "application/json")
                    self.end_headers()
                    self.wfile.write(payload)
                elif self.path == "/v1/jobs/job_img_01/result":
                    self.send_response(200)
                    self.send_header("Content-Type", "image/png")
                    self.end_headers()
                    self.wfile.write(png_bytes)
                elif self.path == "/v1/jobs/job_vid_01/result":
                    self.send_response(200)
                    self.send_header("Content-Type", "video/mp4")
                    self.end_headers()
                    self.wfile.write(mp4_bytes)
                elif self.path == "/v1/jobs/job_voice_01/result":
                    self.send_response(200)
                    self.send_header("Content-Type", "audio/wav")
                    self.end_headers()
                    self.wfile.write(wav_bytes)
                elif self.path == "/v1/ott/manifests/ott_job_vid_01/stream.m3u8":
                    self.send_response(200)
                    self.send_header("Content-Type", "application/vnd.apple.mpegurl")
                    self.end_headers()
                    self.wfile.write(b"#EXTM3U\n#EXT-X-VERSION:3\n#EXTINF:4.0,\nseg_000.ts\n#EXT-X-ENDLIST\n")
                else:
                    self.send_response(404)
                    self.end_headers()

            def do_POST(self):  # noqa: N802
                if self.headers.get("Authorization") != f"Bearer {token}":
                    self.send_response(401)
                    self.end_headers()
                    return
                content_len = int(self.headers.get("Content-Length", "0"))
                _ = self.rfile.read(content_len)
                if self.path == "/v1/generate/image":
                    body = {"job_id": "job_img_01", "status": "COMPLETED"}
                elif self.path == "/v1/generate/video":
                    body = {"job_id": "job_vid_01", "status": "COMPLETED", "output_file_path": "/tmp/job_vid_01.mp4"}
                elif self.path == "/v1/generate/voice":
                    body = {"job_id": "job_voice_01", "status": "COMPLETED"}
                elif self.path == "/v1/ott/package-hls":
                    body = {
                        "content_id": "ott_job_vid_01",
                        "packaged": True,
                        "honest_status": "HLS_DASH_PACKAGED",
                        "hls_manifest_url": "/v1/ott/manifests/ott_job_vid_01/stream.m3u8",
                        "dash_manifest_url": "/v1/ott/manifests/ott_job_vid_01/manifest.mpd",
                    }
                elif self.path == "/v1/ott/playback-token":
                    body = {
                        "content_id": "ott_job_vid_01",
                        "playback_token": "eyJjaWQiOiJvdHRfam9iX3ZpZF8wMSJ9.abcdef1234567890abcdef1234567890",
                        "expires_at": 1_800_000_000,
                    }
                else:
                    self.send_response(404)
                    self.end_headers()
                    return
                self.send_response(200)
                self.send_header("Content-Type", "application/json")
                self.end_headers()
                self.wfile.write(json.dumps(body).encode("utf-8"))

        server = HTTPServer(("127.0.0.1", 0), Handler)
        port = server.server_address[1]
        thread = threading.Thread(target=server.serve_forever, daemon=True)
        thread.start()
        try:
            with tempfile.TemporaryDirectory() as tmp:
                report = run_live_gpu_acceptance(
                    worker_url=f"http://127.0.0.1:{port}",
                    bearer_token=token,
                    output_dir=Path(tmp),
                    allow_insecure_http_for_local_test=True,
                )
                self.assertTrue(report["live_gpu_acceptance_passed"], f"Probe failed: {report}")
                self.assertEqual(report["actual_cost_inr"], 0.0)
                self.assertEqual(report["gpu_model"], "NVIDIA A10G (Contract Test)")
                self.assertEqual(report["vram_total_mb"], 24576)
                self.assertEqual(report["image_acceptance"]["status"], "PASS")
                self.assertIn("inference_time_ms", report["image_acceptance"])
                self.assertEqual(report["image_acceptance"]["width"], 512)
                self.assertEqual(report["image_acceptance"]["height"], 512)
                self.assertEqual(report["video_acceptance"]["status"], "PASS")
                self.assertIn("inference_time_ms", report["video_acceptance"])
                self.assertEqual(report["video_acceptance"]["width"], 704)
                self.assertEqual(report["video_acceptance"]["height"], 480)
                self.assertAlmostEqual(report["video_acceptance"]["duration_seconds"], 4.0, places=2)
                self.assertIn("704x480", report["video_acceptance"]["summary"])
                self.assertEqual(report["ott_acceptance"]["status"], "PASS")
                self.assertTrue(report["ott_acceptance"]["hls_m3u8_verified"])
                self.assertTrue(report["ott_acceptance"]["playback_token_issued"])
                self.assertEqual(report["voice_acceptance"]["status"], "PASS")
                self.assertTrue(report["full_phase2_ai_assets_ready"])
                self.assertEqual(report["final_status"], "GPU_LIVE_VERIFIED")
                self.assertEqual(len(report["model_provenance"]), 3)
                self.assertEqual({p["stage"] for p in report["model_provenance"]}, {"image", "video", "voice"})
                self.assertTrue(
                    all(
                        p["sha256"]
                        and p["job_id"]
                        and p["hf_repo"]
                        and p["model_revision"]
                        and p["license"]
                        and p["inference_provider"]
                        and p["timestamp_utc"]
                        and p["input_prompt_hash"]
                        and len(p["input_prompt_hash"]) == 64
                        for p in report["model_provenance"]
                    )
                )
                self.assertTrue(Path(report["image_acceptance"]["file"]).exists())
                self.assertTrue(Path(report["video_acceptance"]["file"]).exists())
                self.assertTrue(Path(report["voice_acceptance"]["file"]).exists())
                self.assertTrue(Path(report["evidence_json_path"]).exists())
        finally:
            server.shutdown()
            server.server_close()

    def test_queue_manager_persists_full_job_provenance(self) -> None:
        from app import Tier2WorkerService
        from tier2_worker.models import Tier2TaskType

        with tempfile.TemporaryDirectory() as tmp:
            svc = Tier2WorkerService(state_dir=Path(tmp))
            job_dict = svc.submit_and_run(
                task_type=Tier2TaskType.VIDEO,
                model_id="wan_2_1_1_3b",
                payload={"prompt": "Golden dawn over Konark temple cliffs", "duration_seconds": 4},
                project_id="m69_p2_test",
                user_id="owner_bikash",
                estimated_cost_inr=0.0,
                execute_now=True,
            )
            prov = job_dict["provenance"]
            self.assertEqual(prov["model_id"], "wan_2_1_1_3b")
            self.assertEqual(prov["hf_repo"], "Wan-AI/Wan2.1-T2V-1.3B-Diffusers")
            self.assertEqual(prov["model_revision"], "main")
            self.assertEqual(prov["model_license"], "Apache-2.0")
            self.assertEqual(prov["job_id"], job_dict["job_id"])
            self.assertTrue(prov["timestamp_utc"])
            self.assertEqual(len(prov["input_prompt_hash"]), 64)
            self.assertIn("gpu_name", prov["gpu_info"])
            self.assertEqual(prov["generation_status"], "GPU_UNAVAILABLE")
            self.assertTrue(prov["error_message"])
            self.assertEqual(prov["cost_inr"], 0.0)

            svc2 = Tier2WorkerService(state_dir=Path(tmp))
            reloaded = svc2.queue.get_job(job_dict["job_id"])
            self.assertIsNotNone(reloaded)
            self.assertEqual(reloaded.provenance["input_prompt_hash"], prov["input_prompt_hash"])
            self.assertEqual(reloaded.provenance["model_license"], "Apache-2.0")

    def test_mission69_phase2_wan21_probe_and_error_detection(self) -> None:
        token = "local_test_token_bikash_32_chars_ok"
        captured_video_models = []

        class ErrHandler(BaseHTTPRequestHandler):
            def log_message(self, format, *args):  # noqa: A002
                pass

            def do_GET(self):  # noqa: N802
                if self.path.startswith("/health"):
                    payload = json.dumps({
                        "status": "HEALTHY",
                        "auth_configured": True,
                        "gpu": {"gpu_available": True, "gpu_name": "NVIDIA H200 (Contract)", "vram_total_mb": 81920, "vram_free_mb": 80000},
                        "budget": {"budget_cap_inr": 0.0, "actual_spent_inr": 0.0},
                        "models": [{"adapter_id": "kokoro_tts", "runtime_ready": False, "detail_message": "espeak-ng not installed"}],
                    }).encode("utf-8")
                    self.send_response(200)
                    self.send_header("Content-Type", "application/json")
                    self.end_headers()
                    self.wfile.write(payload)
                else:
                    self.send_response(404)
                    self.end_headers()

            def do_POST(self):  # noqa: N802
                length = int(self.headers.get("Content-Length", "0"))
                body_raw = self.rfile.read(length).decode("utf-8")
                parsed = json.loads(body_raw) if body_raw else {}
                if self.path == "/v1/generate/video":
                    captured_video_models.append(parsed.get("model_id"))
                    resp = {"status": "FAILED", "error_message": "401 GatedRepoError: invalid HF_TOKEN"}
                elif self.path == "/v1/generate/image":
                    resp = {"status": "FAILED", "error_message": "CUDA out of memory"}
                else:
                    resp = {"status": "GPU_UNAVAILABLE", "error_message": "espeak-ng not installed"}
                self.send_response(200)
                self.send_header("Content-Type", "application/json")
                self.end_headers()
                self.wfile.write(json.dumps(resp).encode("utf-8"))

        server = HTTPServer(("127.0.0.1", 0), ErrHandler)
        port = server.server_address[1]
        thread = threading.Thread(target=server.serve_forever, daemon=True)
        thread.start()
        try:
            with tempfile.TemporaryDirectory() as tmp:
                res = run_live_gpu_acceptance(
                    worker_url=f"http://127.0.0.1:{port}",
                    bearer_token=token,
                    output_dir=Path(tmp),
                    allow_insecure_http_for_local_test=True,
                    preferred_video_model="wan_2_1_1_3b",
                )
                self.assertEqual(res["preferred_video_model"], "wan_2_1_1_3b")
                self.assertEqual(captured_video_models, ["wan_2_1_1_3b"])
                self.assertEqual(res["final_status"], "INFERENCE_FAILED")
                self.assertFalse(res["live_gpu_acceptance_passed"])
                self.assertTrue(len(res["model_loading_errors"]) >= 2)
                self.assertTrue(any("401" in e or "GatedRepoError" in e for e in res["model_loading_errors"]))
                self.assertTrue(any("out of memory" in e.lower() for e in res["model_loading_errors"]))
        finally:
            server.shutdown()
            server.server_close()


if __name__ == "__main__":
    unittest.main()
