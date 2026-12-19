"""Unit tests for Mission 69 acceptance runner."""

from __future__ import annotations

import shutil
import sys
import tempfile
import unittest
from pathlib import Path

DEPLOY_DIR = Path(__file__).resolve().parents[1] / "deploy"
if str(DEPLOY_DIR) not in sys.path:
    sys.path.insert(0, str(DEPLOY_DIR))

import mission69_acceptance_runner as m69  # noqa: E402


class TestMission69AcceptanceRunner(unittest.TestCase):
    def test_screenplay_and_character_dna_complete(self) -> None:
        pkg = m69.build_short_film_package()
        self.assertEqual(pkg["mission"], "MISSION_69")
        self.assertEqual(pkg["target_duration_seconds"], 32)
        self.assertEqual(len(pkg["scenes"]), 4)
        self.assertEqual(len(pkg["character_dna"]), 2)
        total = sum(s["duration_sec"] for s in pkg["scenes"])
        self.assertEqual(total, 32)

    @unittest.skipUnless(
        shutil.which("ffmpeg") and shutil.which("ffprobe"),
        "ffmpeg/ffprobe required for MP4 validation test",
    )
    def test_mission69_runner_produces_valid_h264_aac_mp4_and_honest_verdict(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            out_dir = Path(tmp)
            report = m69.run_mission69_acceptance(output_dir=out_dir)

            self.assertFalse(report["mission_69_genuine_ai_film_accepted"])
            self.assertEqual(report["actual_expenditure_inr"], 0.0)
            self.assertEqual(report["C_generated_assets"]["technical_reel_mp4"]["honest_label"], "TIER1_FFMPEG_TECHNICAL_PROOF_NOT_AI_GPU_VIDEO")
            self.assertEqual(report["C_generated_assets"]["ai_gpu_clips"], [])

            probe = report["G_ffprobe_validation"]
            self.assertTrue(probe["valid"], f"FFprobe checks failed: {probe}")
            self.assertEqual(probe["video_codec"], "h264")
            self.assertEqual(probe["audio_codec"], "aac")
            self.assertEqual(probe["width"], 1280)
            self.assertEqual(probe["height"], 720)
            self.assertGreaterEqual(probe["format_duration_sec"], 30.0)
            self.assertLessEqual(probe["av_sync_delta_sec"], 0.2)
            self.assertEqual(len(probe["sha256"]), 64)

            self.assertTrue((out_dir / "mission69_screenplay.json").exists())
            self.assertTrue((out_dir / "adya_first_dawn_m69.srt").exists())
            self.assertTrue((out_dir / "MISSION_69_ACCEPTANCE_REPORT.json").exists())
            self.assertTrue((out_dir / "MISSION_69_ACCEPTANCE_REPORT.md").exists())


if __name__ == "__main__":
    unittest.main()
