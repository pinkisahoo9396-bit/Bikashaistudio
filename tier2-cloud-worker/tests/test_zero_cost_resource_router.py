"""Unit tests for ₹0.00 Autonomous Resource Rotation, Mission 69 APK Gate & CEO Ledger."""

from __future__ import annotations

import hashlib
import json
import sys
import tempfile
import unittest
import zipfile
from pathlib import Path

DEPLOY_DIR = Path(__file__).resolve().parents[1] / "deploy"
if str(DEPLOY_DIR) not in sys.path:
    sys.path.insert(0, str(DEPLOY_DIR))

import zero_cost_resource_router as router


class ZeroCostResourceRouterTest(unittest.TestCase):
    def setUp(self) -> None:
        self._tmp = tempfile.TemporaryDirectory()
        self.tmp_dir = Path(self._tmp.name)
        self.sample_mp4_bytes = b"\x00\x00\x00\x18ftypmp42genuine_m69_bytes"
        self.sample_sha = hashlib.sha256(self.sample_mp4_bytes).hexdigest()
        self.src_mp4 = self.tmp_dir / "adya_first_dawn_m69_genuine_ai_film.mp4"
        self.src_mp4.write_bytes(self.sample_mp4_bytes)

    def tearDown(self) -> None:
        self._tmp.cleanup()

    def _make_apk(self, name: str, payload: bytes | None) -> Path:
        apk = self.tmp_dir / name
        with zipfile.ZipFile(apk, "w") as zf:
            zf.writestr("AndroidManifest.xml", b"manifest")
            if payload is not None:
                zf.writestr(router.EMBEDDED_MP4_ENTRY, payload)
        return apk

    def test_01_stale_apk_missing_mp4_is_rejected_and_blocks_ftl(self) -> None:
        stale_apk = self._make_apk("stale.apk", payload=None)
        apk_check = router.verify_mission69_apk(
            apk_path=stale_apk,
            source_mp4_path=self.src_mp4,
            expected_mp4_sha256=self.sample_sha,
            check_signature=False,
        )
        self.assertFalse(apk_check["passed"])
        self.assertFalse(apk_check["embedded_mp4_present"])

        resources = router.evaluate_free_tier_resources(env={"GCP_SA_KEY": "present_placeholder_for_test"})
        ftl_gate = router.check_ftl_spark_dispatch_gate(
            apk_check=apk_check,
            ftl_resource=resources["firebase_test_lab_spark"],
            run_requested=True,
            owner_confirmed_spark=True,
            requested_physical_runs=1,
        )
        self.assertFalse(ftl_gate["dispatch_allowed"])
        self.assertTrue(any("BLOCKED_APK_MP4_GATE" in b for b in ftl_gate["blockers"]))

    def test_02_mismatched_mp4_sha256_is_rejected(self) -> None:
        bad_apk = self._make_apk("bad.apk", payload=b"corrupted_video_bytes")
        apk_check = router.verify_mission69_apk(
            apk_path=bad_apk,
            source_mp4_path=self.src_mp4,
            expected_mp4_sha256=self.sample_sha,
            check_signature=False,
        )
        self.assertFalse(apk_check["passed"])
        self.assertTrue(apk_check["embedded_mp4_present"])
        self.assertFalse(apk_check["embedded_matches_expected"])

    def test_03_valid_apk_with_matching_mp4_passes_and_allows_spark_gate(self) -> None:
        good_apk = self._make_apk("good.apk", payload=self.sample_mp4_bytes)
        apk_check = router.verify_mission69_apk(
            apk_path=good_apk,
            source_mp4_path=self.src_mp4,
            expected_mp4_sha256=self.sample_sha,
            check_signature=False,
        )
        self.assertTrue(apk_check["passed"])
        self.assertTrue(apk_check["embedded_matches_source"])
        self.assertTrue(apk_check["embedded_matches_expected"])

        resources = router.evaluate_free_tier_resources(
            env={"GCP_SA_KEY": "configured_dummy_check"},
            usage_state={"firebase_test_lab_spark": {"physical_runs_used_today": 2, "virtual_runs_used_today": 4}},
        )
        ftl_gate = router.check_ftl_spark_dispatch_gate(
            apk_check=apk_check,
            ftl_resource=resources["firebase_test_lab_spark"],
            run_requested=True,
            owner_confirmed_spark=True,
            requested_physical_runs=1,
            requested_virtual_runs=2,
        )
        self.assertTrue(ftl_gate["dispatch_allowed"])
        self.assertFalse(ftl_gate["distinct_devices_guaranteed"])
        self.assertEqual(ftl_gate["expected_cost_inr"], 0.0)

    def test_04_ftl_spark_daily_run_cap_enforced_strictly(self) -> None:
        good_apk = self._make_apk("good2.apk", payload=self.sample_mp4_bytes)
        apk_check = router.verify_mission69_apk(
            apk_path=good_apk,
            source_mp4_path=self.src_mp4,
            expected_mp4_sha256=self.sample_sha,
            check_signature=False,
        )
        resources = router.evaluate_free_tier_resources(
            env={"GCP_SA_KEY": "configured_dummy_check"},
            usage_state={"firebase_test_lab_spark": {"physical_runs_used_today": 5, "virtual_runs_used_today": 10}},
        )
        ftl_gate = router.check_ftl_spark_dispatch_gate(
            apk_check=apk_check,
            ftl_resource=resources["firebase_test_lab_spark"],
            run_requested=True,
            owner_confirmed_spark=True,
            requested_physical_runs=1,
            requested_virtual_runs=0,
        )
        self.assertFalse(ftl_gate["dispatch_allowed"])
        self.assertTrue(any("QUOTA_EXHAUSTED" in b for b in ftl_gate["blockers"]))

    def test_05_automatic_free_gpu_rotation_and_local_fallback(self) -> None:
        # 1. ZeroGPU available -> selects ZeroGPU
        res_hf = router.evaluate_free_tier_resources(
            env={"TIER2_HF_SPACE_URL": "https://example.hf.space", "HF_TOKEN": "token_placeholder_12345"},
            usage_state={"hf_spaces_zerogpu": {"used_seconds_today": 60}},
        )
        self.assertEqual(router.select_gpu_provider_with_fallback(res_hf, 60)["selected_provider"], "hf_spaces_zerogpu")

        # 2. ZeroGPU exhausted -> rotates to Kaggle
        res_kaggle = router.evaluate_free_tier_resources(
            env={
                "TIER2_HF_SPACE_URL": "https://example.hf.space",
                "HF_TOKEN": "token_placeholder_12345",
                "KAGGLE_USERNAME": "owner",
                "KAGGLE_KEY": "kaggle_key_placeholder",
            },
            usage_state={"hf_spaces_zerogpu": {"used_seconds_today": 300}},
        )
        route_k = router.select_gpu_provider_with_fallback(res_kaggle, 60)
        self.assertEqual(route_k["selected_provider"], "kaggle_notebooks_gpu")
        self.assertFalse(route_k["bypass_or_fake_accounts_used"])

        # 3. ZeroGPU & Kaggle exhausted -> rotates to Colab T4 when allocated
        res_colab = router.evaluate_free_tier_resources(
            env={"TIER2_COLAB_HTTPS_ENDPOINT": "https://colab.example.com"},
            usage_state={"google_colab_free_gpu": {"gpu_currently_allocated": True}},
        )
        self.assertEqual(router.select_gpu_provider_with_fallback(res_colab, 60)["selected_provider"], "google_colab_free_gpu")

        # 4. All cloud GPU unavailable -> safe local FFmpeg/Media3/Room fallback
        res_none = router.evaluate_free_tier_resources(env={})
        route_local = router.select_gpu_provider_with_fallback(res_none, 60)
        self.assertEqual(route_local["selected_provider"], "local_ffmpeg_media3_room")
        self.assertEqual(route_local["estimated_cost_inr"], 0.0)

    def test_06_official_caveats_and_zero_cost_ledger_integrity(self) -> None:
        resources = router.evaluate_free_tier_resources(env={"GITHUB_REPO_VISIBILITY": "public"})
        self.assertIn("5 minutes/day", resources["hf_spaces_zerogpu"]["official_caveat"])
        self.assertIn("NOT a guaranteed entitlement", resources["kaggle_notebooks_gpu"]["official_caveat"])
        self.assertIn("NOT guaranteed", resources["google_colab_free_gpu"]["official_caveat"])
        self.assertIn("NOT guarantee 15 distinct device", resources["firebase_test_lab_spark"]["official_caveat"])
        self.assertIn("public repositories", resources["github_actions_standard"]["official_caveat"])

        good_apk = self._make_apk("good3.apk", payload=self.sample_mp4_bytes)
        apk_check = router.verify_mission69_apk(good_apk, self.src_mp4, self.sample_sha, check_signature=False)
        route = router.select_gpu_provider_with_fallback(resources, 60)
        ftl_gate = router.check_ftl_spark_dispatch_gate(apk_check, resources["firebase_test_lab_spark"], False, False)
        ledger = router.build_supreme_ceo_resource_ledger(apk_check, resources, route, ftl_gate)
        self.assertEqual(ledger["actual_cost_inr"], 0.0)
        self.assertTrue(ledger["within_zero_cost_cap"])
        self.assertFalse(ledger["fake_accounts_or_bypass_allowed"])
        self.assertFalse(ledger["mission_69_genuine_ai_film_accepted"])
        self.assertEqual(ledger["preservation"]["room_database_version"], 40)
        self.assertTrue(json.dumps(ledger))

    def test_07_wif_oidc_preferred_and_uncertain_or_paid_billing_blocked(self) -> None:
        good_apk = self._make_apk("good4.apk", payload=self.sample_mp4_bytes)
        apk_check = router.verify_mission69_apk(good_apk, self.src_mp4, self.sample_sha, check_signature=False)
        resources = router.evaluate_free_tier_resources(
            env={
                "GCP_WORKLOAD_IDENTITY_PROVIDER": "projects/147740048561/locations/global/workloadIdentityPools/github/providers/oidc",
                "GCP_SERVICE_ACCOUNT": "ftl-runner@gen-lang-client-0423243904.iam.gserviceaccount.com",
                "GCP_SA_KEY": "should_not_override_wif",
            }
        )
        self.assertEqual(resources["firebase_test_lab_spark"]["auth_mode"], "WIF_OIDC")

        paid_gate = router.check_ftl_spark_dispatch_gate(
            apk_check=apk_check,
            ftl_resource=resources["firebase_test_lab_spark"],
            run_requested=True,
            owner_confirmed_spark=True,
            billing_status="PAID_BILLING_ENABLED",
        )
        self.assertFalse(paid_gate["dispatch_allowed"])
        self.assertTrue(any("COST_UNCERTAIN_OR_PAID_BLOCKED" in b for b in paid_gate["blockers"]))

        unknown_gate = router.check_ftl_spark_dispatch_gate(
            apk_check=apk_check,
            ftl_resource=resources["firebase_test_lab_spark"],
            run_requested=True,
            owner_confirmed_spark=True,
            billing_status="UNKNOWN",
        )
        self.assertFalse(unknown_gate["dispatch_allowed"])
        self.assertTrue(any("COST_UNCERTAIN_OR_PAID_BLOCKED" in b for b in unknown_gate["blockers"]))


if __name__ == "__main__":
    unittest.main()
