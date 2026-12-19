import os
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock

WORKER_ROOT = Path(__file__).resolve().parents[1]
if str(WORKER_ROOT) not in sys.path:
    sys.path.insert(0, str(WORKER_ROOT))

from app import Tier2WorkerService
from tier2_worker.auth import WorkerAuthenticator
from tier2_worker.ott_streaming import (
    mint_playback_token,
    package_hls_dash,
    resolve_ott_media_type,
    verify_playback_token,
)


class OttStreamingTests(unittest.TestCase):
    def test_missing_and_invalid_mp4_are_honestly_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            res_missing = package_hls_dash("mov_01", str(root / "absent.mp4"), root / "out")
            self.assertFalse(res_missing["packaged"])
            self.assertEqual(res_missing["honest_status"], "INVALID_SOURCE_MP4")

            bad_file = root / "bad.mp4"
            bad_file.write_bytes(b"\x00" * 600)
            res_bad = package_hls_dash("mov_01", str(bad_file), root / "out")
            self.assertFalse(res_bad["packaged"])
            self.assertEqual(res_bad["honest_status"], "INVALID_SOURCE_MP4")

    def test_honest_ffmpeg_unavailable_when_binary_absent(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            mp4 = root / "valid.mp4"
            buf = bytearray(1024)
            buf[4:12] = b"ftypisom"
            mp4.write_bytes(bytes(buf))

            with mock.patch("tier2_worker.ott_streaming.shutil.which", return_value=None):
                res = package_hls_dash("mov_valid", str(mp4), root / "streams")
            self.assertFalse(res["packaged"])
            self.assertEqual(res["honest_status"], "FFMPEG_UNAVAILABLE")
            self.assertIsNone(res["hls_manifest_url"])

    def test_hmac_playback_token_mint_verify_tamper_and_expiry(self):
        secret = "test_ott_hmac_secret_98765"
        issued = mint_playback_token(
            content_id="ott_mov_alpha",
            user_id="owner_bikash",
            ttl_seconds=300,
            signing_secret=secret,
            now_epoch=1_700_000_000,
        )
        token = issued["playback_token"]
        self.assertTrue(
            verify_playback_token(token, "ott_mov_alpha", signing_secret=secret, now_epoch=1_700_000_100)
        )
        self.assertFalse(
            verify_playback_token(token, "ott_mov_other", signing_secret=secret, now_epoch=1_700_000_100)
        )
        self.assertFalse(
            verify_playback_token(token, "ott_mov_alpha", signing_secret="wrong", now_epoch=1_700_000_100)
        )
        self.assertFalse(
            verify_playback_token(token, "ott_mov_alpha", signing_secret=secret, now_epoch=1_700_000_999)
        )

    def test_service_facade_rejects_traversal_and_enforces_source_confinement(self):
        with tempfile.TemporaryDirectory() as tmp:
            svc = Tier2WorkerService(
                state_dir=Path(tmp),
                authenticator=WorkerAuthenticator(configured_tokens=["test_token_123"]),
            )
            with self.assertRaises(ValueError):
                svc.resolve_ott_manifest_file("../escape", "stream.m3u8")
            with tempfile.NamedTemporaryFile(suffix=".mp4") as outside_file:
                with self.assertRaises(PermissionError):
                    svc.resolve_ott_source_mp4(source_mp4_path=outside_file.name)
            with self.assertRaises(PermissionError):
                svc.resolve_ott_source_mp4(source_mp4_path="/etc/passwd")
            with self.assertRaises(FileNotFoundError):
                svc.resolve_ott_source_mp4(job_id="nonexistent_job")

            self.assertEqual(resolve_ott_media_type("stream.m3u8"), "application/vnd.apple.mpegurl")
            self.assertEqual(resolve_ott_media_type("manifest.mpd"), "application/dash+xml")
            self.assertEqual(resolve_ott_media_type("seg_000.ts"), "video/mp2t")
            self.assertEqual(resolve_ott_media_type("chunk.m4s"), "video/iso.segment")

    def test_real_ffmpeg_mp4_to_hls_and_dash_packaging_with_signed_token(self):
        ffmpeg_bin = shutil.which("ffmpeg")
        if not ffmpeg_bin:
            self.skipTest("ffmpeg binary unavailable on host")
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            src_mp4 = root / "paabx_source.mp4"
            cmd = [
                ffmpeg_bin, "-y",
                "-f", "lavfi", "-i", "testsrc2=size=320x180:rate=24:duration=2",
                "-f", "lavfi", "-i", "sine=frequency=440:sample_rate=44100:duration=2",
                "-c:v", "libx264", "-pix_fmt", "yuv420p", "-preset", "ultrafast",
                "-c:a", "aac", "-b:a", "64k",
                "-movflags", "+faststart",
                str(src_mp4),
            ]
            proc = subprocess.run(cmd, capture_output=True, text=True, timeout=60)
            self.assertEqual(proc.returncode, 0, f"ffmpeg synth failed: {proc.stderr[-300:]}")
            self.assertTrue(src_mp4.exists() and src_mp4.stat().st_size > 2048)

            out_root = root / "ott_streams"
            pkg = package_hls_dash("paabx_film_real_01", str(src_mp4), out_root)
            self.assertTrue(pkg["packaged"], f"HLS packaging failed: {pkg}")
            self.assertEqual(pkg["honest_status"], "HLS_DASH_PACKAGED")
            self.assertEqual(pkg["hls_manifest_url"], "/v1/ott/manifests/paabx_film_real_01/stream.m3u8")

            m3u8_file = out_root / "paabx_film_real_01" / "stream.m3u8"
            seg0 = out_root / "paabx_film_real_01" / "seg_000.ts"
            mpd_file = out_root / "paabx_film_real_01" / "manifest.mpd"
            self.assertTrue(m3u8_file.exists())
            self.assertIn("#EXTM3U", m3u8_file.read_text(encoding="utf-8"))
            self.assertTrue(seg0.exists() and seg0.stat().st_size > 0)
            self.assertTrue(mpd_file.exists())
            self.assertIn("<MPD", mpd_file.read_text(encoding="utf-8"))

            token_info = mint_playback_token(
                content_id="paabx_film_real_01",
                user_id="owner_bikash",
                ttl_seconds=600,
                signing_secret="paabx_real_test_secret_123456",
            )
            self.assertTrue(
                verify_playback_token(
                    token_info["playback_token"],
                    "paabx_film_real_01",
                    signing_secret="paabx_real_test_secret_123456",
                )
            )


if __name__ == "__main__":
    unittest.main()
