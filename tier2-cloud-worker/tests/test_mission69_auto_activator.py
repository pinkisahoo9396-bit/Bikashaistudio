"""Unit tests for Mission 69 Autonomous Live Activator."""

from __future__ import annotations

import json
import os
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock

DEPLOY_DIR = Path(__file__).resolve().parents[1] / "deploy"
if str(DEPLOY_DIR) not in sys.path:
    sys.path.insert(0, str(DEPLOY_DIR))

import mission69_auto_activator as activator  # noqa: E402


REQUIRED_7_REPORTS = [
    "HUGGINGFACE_DEPLOYMENT_REPORT.json",
    "LIVE_GPU_INFERENCE_REPORT.json",
    "AI_VIDEO_GENERATION_REPORT.json",
    "FINAL_MP4_VERIFICATION.json",
    "ANDROID_PLAYBACK_REPORT.json",
    "GALLERY_EXPORT_REPORT.json",
    "MISSION_69_FINAL_ACCEPTANCE.json",
]


class TestMission69AutoActivator(unittest.TestCase):
    def test_fail_closed_and_writes_all_7_reports_without_secrets(self) -> None:
        fake_token = "SUPER_SECRET_TEST_TOKEN_9876543210"
        with tempfile.TemporaryDirectory() as tmp:
            out_dir = Path(tmp) / "m69"
            env_patch = {
                "TIER2_WORKER_URL": "",
                "TIER2_WORKER_AUTH_TOKENS": "",
                "TIER2_WORKER_TOKEN": fake_token,
                "HF_TOKEN": "",
            }
            with mock.patch.dict(os.environ, env_patch, clear=False):
                # Force URL unset so probe fails closed while ensuring fake_token never leaks.
                os.environ.pop("TIER2_WORKER_URL", None)
                result = activator.run_autonomous_activation(out_dir=out_dir)

            self.assertFalse(result["mission_69_genuine_ai_film_accepted"])
            self.assertEqual(result["overall_status"], "OWNER_SETUP_REQUIRED")
            for fname in REQUIRED_7_REPORTS:
                fpath = out_dir / fname
                self.assertTrue(fpath.exists(), f"Missing {fname}")
                raw = fpath.read_text(encoding="utf-8")
                self.assertNotIn(fake_token, raw, f"Secret leaked in {fname}")
                parsed = json.loads(raw)
                self.assertIsInstance(parsed, dict)

    def test_inspect_zerogpu_bundle_real_zip(self) -> None:
        info = activator.inspect_zerogpu_bundle(activator.DEFAULT_BUNDLE_ZIP)
        self.assertTrue(info["exists"])
        self.assertTrue(info["zip_integrity_ok"])
        self.assertTrue(info["python_syntax_compile_ok"])
        self.assertTrue(info["wan_2_1_t2v_only_verified"])
        self.assertTrue(info["has_espeak_ng_pkg"])
        self.assertTrue(info["has_ffmpeg_pkg"])
        self.assertTrue(info["has_kokoro_req"])
        self.assertTrue(info["health_endpoint_present"])
        self.assertTrue(info["bearer_auth_guard_present"])

    def test_redact_secrets_masks_known_patterns_and_env_tokens(self) -> None:
        sample = "auth=hf_abcdefghijklmnopqrstuvwxyz123456 tok=my_custom_secret_token"
        cleaned = activator.redact_secrets(sample, ["my_custom_secret_token"])
        self.assertNotIn("hf_abcdefghijklmnopqrstuvwxyz123456", cleaned)
        self.assertNotIn("my_custom_secret_token", cleaned)
        self.assertIn("[REDACTED_SECRET]", cleaned)

    @unittest.skipUnless(shutil.which("ffmpeg") and shutil.which("ffprobe"), "ffmpeg/ffprobe required")
    def test_mux_genuine_ai_mp4_and_verify_decode(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            tdir = Path(tmp)
            vid = tdir / "src.mp4"
            aud = tdir / "src.wav"
            out = tdir / "muxed.mp4"
            subprocess.run(
                [
                    "ffmpeg", "-y", "-f", "lavfi", "-i", "testsrc=duration=2:size=320x240:rate=24",
                    "-c:v", "libx264", "-pix_fmt", "yuv420p", str(vid),
                ],
                check=True,
                capture_output=True,
            )
            subprocess.run(
                [
                    "ffmpeg", "-y", "-f", "lavfi", "-i", "sine=frequency=440:duration=2",
                    "-ar", "48000", "-ac", "2", str(aud),
                ],
                check=True,
                capture_output=True,
            )
            res = activator.mux_genuine_ai_mp4(vid, aud, out)
            self.assertTrue(res["ok"])
            ver = res["verification"]
            self.assertTrue(ver["valid"])
            self.assertTrue(ver["checks"]["h264_video"])
            self.assertTrue(ver["checks"]["aac_audio"])
            self.assertTrue(ver["checks"]["complete_ffmpeg_decode_passed"])
            self.assertTrue(ver["checks"]["av_sync_verified"])

    def test_ingest_colab_evidence_zip_blocks_zip_slip(self) -> None:
        import zipfile
        with tempfile.TemporaryDirectory() as tmp:
            tdir = Path(tmp)
            bad_zip = tdir / "evil.zip"
            with zipfile.ZipFile(bad_zip, "w") as zf:
                zf.writestr("../escape.txt", "blocked")
            res = activator.ingest_colab_evidence_zip(bad_zip, tdir / "out")
            self.assertFalse(res["verified"])
            self.assertIn("unsafe zip path", res["error"])


if __name__ == "__main__":
    unittest.main()
