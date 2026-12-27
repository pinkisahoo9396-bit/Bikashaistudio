"""Unit tests for Tier 3.1.1 Autonomous Owner Setup & Free GPU Preflight Verifier."""

from __future__ import annotations

import sys
import tempfile
import unittest
from pathlib import Path

WORKER_ROOT = Path(__file__).resolve().parents[1]
if str(WORKER_ROOT) not in sys.path:
    sys.path.insert(0, str(WORKER_ROOT))

from deploy.tier311_setup_preflight import audit_tier311_setup_readiness  # noqa: E402


class TestTier311SetupPreflight(unittest.TestCase):
    def test_all_deployment_files_present_valid_and_secret_free(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            report = audit_tier311_setup_readiness(state_dir=Path(tmp))
            self.assertEqual(report["phase"], "TIER_3_1_1")
            self.assertEqual(report["budget_cap_inr"], 0.0)
            self.assertEqual(report["actual_spent_inr"], 0.0)
            self.assertTrue(report["deployment_files_ready"], f"Missing or invalid files: {report}")
            self.assertEqual(report["missing_files"], [])
            self.assertEqual(report["secret_leaks_detected"], [])
            self.assertTrue(report["hf_zerogpu_manifest_valid"])

            ci = report["android_cloud_lab_workflow_checks"]
            self.assertTrue(ci["kvm_emulator_matrix_configured"])
            self.assertTrue(ci["firebase_test_lab_physical_configured"])
            self.assertTrue(ci["tier3_tests_included"])
            self.assertTrue(ci["mediacodec_and_mediastore_checks"])
            self.assertTrue(ci["redacts_secrets_from_logcat"])

    def test_free_gpu_options_honestly_disclose_card_requirements_and_models(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            report = audit_tier311_setup_readiness(state_dir=Path(tmp))
            options = {opt["id"]: opt for opt in report["free_gpu_options"]}
            self.assertFalse(options["hf_spaces_zerogpu"]["requires_credit_card"])
            self.assertTrue(options["hf_spaces_zerogpu"]["permanent_https"])
            self.assertTrue(options["modal_starter_conditional"]["requires_credit_card"])
            self.assertFalse(options["kaggle_dual_t4"]["permanent_https"])
            self.assertFalse(options["google_colab_free"]["permanent_https"])

            # Verify all 4 worker adapters covering all 5 required models are audited honestly
            model_ids = {m["adapter_id"] for m in report["models_readiness"]}
            self.assertEqual(
                model_ids,
                {"flux_1_schnell", "ltx_video_and_wan21", "kokoro_tts", "musetalk_lipsync"},
            )
            combined_names = " | ".join(m["model_name"] for m in report["models_readiness"])
            for expected_model in ("FLUX.1-schnell", "LTX-Video", "Wan2.1", "Kokoro", "MuseTalk"):
                self.assertIn(expected_model, combined_names)
            # On CPU-only host, live_gpu_verified MUST remain False (zero fabricated GPU claims)
            if not report["host_gpu_available"]:
                self.assertFalse(report["live_gpu_verified"])

    def test_tier321_deployment_fixes_and_first_film_acceptance_runner(self) -> None:
        import json
        from tier2_worker.live_verifier import RealModelVerificationRunner

        # 1) Verify HF ZeroGPU runtime requirements and @spaces.GPU inference wrapper exist
        req_path = WORKER_ROOT / "deploy" / "requirements-hf-zerogpu.txt"
        self.assertTrue(req_path.exists())
        req_text = req_path.read_text(encoding="utf-8")
        for pkg in ("gradio", "spaces", "torch", "diffusers", "imageio[ffmpeg]"):
            self.assertIn(pkg, req_text)

        app_text = (WORKER_ROOT / "deploy" / "hf_zerogpu_app.py").read_text(encoding="utf-8")
        self.assertIn("class ZeroGpuTier2WorkerService", app_text)
        self.assertIn("@gpu_decorator(duration=120)", app_text)

        with tempfile.TemporaryDirectory() as tmp:
            audit = audit_tier311_setup_readiness(state_dir=Path(tmp))
            self.assertTrue(audit["hf_zerogpu_manifest_valid"])
            self.assertTrue(audit["hf_zerogpu_inference_gpu_wrapped"])
            self.assertTrue(audit["hf_zerogpu_runtime_requirements_ready"])
            self.assertTrue(audit["port_env_handling_valid"])
            self.assertTrue(audit["bearer_auth_guard_valid"])
            self.assertTrue(audit["firebase_test_lab_project_parity"])

            # 2) Offline / unconfigured GPU -> OWNER_SETUP_REQUIRED, zero cost
            unconfigured = RealModelVerificationRunner("", "", Path(tmp) / "out_unconf")
            res_unconf = unconfigured.run_first_cinematic_film_acceptance()
            self.assertEqual(res_unconf["deployment_status"], "OWNER_SETUP_REQUIRED")
            self.assertEqual(res_unconf["actual_cost_inr"], 0.0)
            self.assertEqual(len(res_unconf["checks"]), 2)

            # 3) Worker reporting paid spend > ₹0.00 -> BLOCKED immediately before inference
            def paid_requester(method, url, headers, body):
                payload = json.dumps({
                    "auth_configured": True,
                    "gpu": {"gpu_available": True, "gpu_name": "Paid-GPU", "vram_free_mb": 24000},
                    "budget": {"budget_cap_inr": 0.0, "actual_spent_inr": 5.0},
                }).encode("utf-8")
                return 200, payload

            paid_runner = RealModelVerificationRunner(
                "https://example-zerogpu.hf.space",
                "test_token_1234567890",
                Path(tmp) / "out_paid",
                http_requester=paid_requester,
            )
            res_paid = paid_runner.run_first_cinematic_film_acceptance()
            self.assertEqual(res_paid["deployment_status"], "BLOCKED")
            self.assertIn("ZERO_COST_CAP_VIOLATION", res_paid["summary"])

            # 4) Healthy ₹0.00 GPU harness returning valid PNG (IHDR 64x64) + valid MP4 (ftyp + moov)
            import struct
            png_bytes = (
                b"\x89PNG\r\n\x1a\n"
                + struct.pack(">I", 13)
                + b"IHDR"
                + struct.pack(">IIBBBBB", 1024, 576, 8, 2, 0, 0, 0)
                + b"\x00\x00\x00\x00"
                + b"\x00" * 64
            )
            mp4_bytes = b"\x00\x00\x00\x18ftypisom\x00\x00\x02\x00isomavc1" + b"\x00\x00\x00\x08moov" + (b"\x00" * 512)
            captured_video_payload = {}

            def live_requester(method, url, headers, body):
                if url.endswith("/health"):
                    return 200, json.dumps({
                        "auth_configured": True,
                        "gpu": {"gpu_available": True, "gpu_name": "NVIDIA H200 ZeroGPU", "vram_free_mb": 70000},
                        "budget": {"budget_cap_inr": 0.0, "actual_spent_inr": 0.0},
                    }).encode("utf-8")
                if url.endswith("/v1/generate/image"):
                    return 200, json.dumps({"job_id": "img_321", "status": "COMPLETED"}).encode("utf-8")
                if url.endswith("/v1/jobs/img_321/result"):
                    return 200, png_bytes
                if url.endswith("/v1/generate/video"):
                    captured_video_payload.update(json.loads(body.decode("utf-8"))["payload"])
                    return 200, json.dumps({"job_id": "vid_321", "status": "COMPLETED"}).encode("utf-8")
                if url.endswith("/v1/jobs/vid_321/result"):
                    return 200, mp4_bytes
                return 404, b"{}"

            live_runner = RealModelVerificationRunner(
                "https://example-zerogpu.hf.space",
                "test_token_1234567890",
                Path(tmp) / "out_live",
                http_requester=live_requester,
            )
            res_live = live_runner.run_first_cinematic_film_acceptance(target_duration_seconds=18)
            self.assertEqual(res_live["deployment_status"], "LIVE VERIFIED")
            self.assertEqual(res_live["actual_cost_inr"], 0.0)
            self.assertEqual(res_live["checks"][0]["status"], "LIVE VERIFIED")
            self.assertEqual(res_live["checks"][1]["status"], "LIVE VERIFIED")
            self.assertIn("character_reference_prompt", captured_video_payload)
            self.assertIn("camera_prompt", captured_video_payload)
            self.assertEqual(captured_video_payload["duration_seconds"], 6)

    def test_tier323_zerogpu_health_frame_alignment_and_live_probe(self) -> None:
        from unittest.mock import patch
        from deploy import hf_zerogpu_app
        from deploy.live_gpu_acceptance_probe import run_live_gpu_acceptance
        from tier2_worker.model_adapters import _compute_valid_video_frame_count

        # 1) LTX-Video requires 8*k+1 frames; Wan 2.1 requires 4*k+1 frames for every valid duration
        for sec in range(2, 11):
            ltx_frames = _compute_valid_video_frame_count("ltx_video", sec)
            wan_frames = _compute_valid_video_frame_count("wan_2_1_1_3b", sec)
            self.assertEqual(ltx_frames % 8, 1, f"LTX frame count {ltx_frames} for {sec}s violates 8k+1")
            self.assertEqual(wan_frames % 4, 1, f"Wan frame count {wan_frames} for {sec}s violates 4k+1")
            self.assertGreaterEqual(ltx_frames, 25)
            self.assertGreaterEqual(wan_frames, 33)

        # 2) ZeroGpuTier2WorkerService stays strictly honest on CPU-only host (never fakes GPU)
        with tempfile.TemporaryDirectory() as tmp:
            svc = hf_zerogpu_app.ZeroGpuTier2WorkerService(state_dir=Path(tmp))
            cpu_health = svc.health_payload()
            self.assertFalse(cpu_health["gpu"]["gpu_available"])
            diag = cpu_health["deployment_diagnostics"]
            self.assertIn("port", diag)
            self.assertIn("vram_eligibility", diag)
            self.assertFalse(diag["vram_eligibility"]["flux_1_schnell"])
            self.assertFalse(diag["vram_eligibility"]["ltx_video"])
            self.assertTrue(diag["state_dir_writable"])

            # 3) On genuine HF ZeroGPU runtime, health_payload delegates to @spaces.GPU probe & caches
            probe_calls = {"count": 0}

            def fake_zerogpu_probe():
                probe_calls["count"] += 1
                return {
                    "service": "bikash-ai-studio-tier2-cloud-worker",
                    "status": "HEALTHY",
                    "auth_configured": True,
                    "gpu": {"gpu_available": True, "gpu_name": "NVIDIA H200 ZeroGPU", "vram_free_mb": 70000},
                    "budget": {"budget_cap_inr": 0.0, "actual_spent_inr": 0.0},
                }

            svc._probe_health_on_zerogpu = fake_zerogpu_probe
            with patch.object(hf_zerogpu_app, "_is_hf_zerogpu_runtime", return_value=True):
                first = svc.health_payload()
                second = svc.health_payload()
                forced = svc.health_payload(force_gpu_probe=True)
            self.assertTrue(first["gpu"]["gpu_available"])
            self.assertFalse(first["zerogpu_health_cached"])
            self.assertTrue(first["deployment_diagnostics"]["vram_eligibility"]["ltx_video"])
            self.assertTrue(first["deployment_diagnostics"]["vram_eligibility"]["wan_2_1_1_3b"])
            self.assertTrue(second["zerogpu_health_cached"])
            self.assertFalse(forced["zerogpu_health_cached"])
            self.assertEqual(probe_calls["count"], 2)

            # 4) Verify GET / redirect route is present in hf_zerogpu_app.py for HF Spaces readiness
            app_source = (WORKER_ROOT / "deploy" / "hf_zerogpu_app.py").read_text(encoding="utf-8")
            self.assertIn('@fastapi_app.get("/"', app_source)

            # 5) Live GPU probe honestly returns OWNER_SETUP_REQUIRED when env vars are unset & blocks HTTP
            unconf = run_live_gpu_acceptance(worker_url="", bearer_token="", output_dir=Path(tmp) / "ev1")
            self.assertEqual(unconf["health_status"], "OWNER_SETUP_REQUIRED")
            self.assertFalse(unconf["live_gpu_acceptance_passed"])
            self.assertTrue(Path(unconf["evidence_json_path"]).exists())

            insecure = run_live_gpu_acceptance(
                worker_url="http://insecure.example.com",
                bearer_token="valid_secret_token_123456",
                output_dir=Path(tmp) / "ev2",
            )
            self.assertEqual(insecure["health_status"], "BLOCKED")
            self.assertFalse(insecure["live_gpu_acceptance_passed"])
            self.assertTrue(Path(insecure["evidence_json_path"]).exists())

    def test_firebase_test_lab_project_parity_without_secret_google_services(self) -> None:
        import json
        import shutil
        from deploy.tier311_setup_preflight import EXPECTED_FIREBASE_PROJECT_ID

        real_root = WORKER_ROOT.parent
        with tempfile.TemporaryDirectory() as tmp:
            fake_root = Path(tmp)
            # Minimal symlinks mirroring a clean public GitHub Actions checkout without app/google-services.json
            (fake_root / "app").mkdir(parents=True, exist_ok=True)
            for item in real_root.iterdir():
                if item.name in ("app", "BIKASH_TIER2_HF_ZEROGPU_SPACE_BUNDLE.zip"):
                    continue
                (fake_root / item.name).symlink_to(item)
            for app_item in (real_root / "app").iterdir():
                if app_item.name == "google-services.json":
                    continue
                (fake_root / "app" / app_item.name).symlink_to(app_item)

            res_absent = audit_tier311_setup_readiness(repo_root=fake_root, state_dir=fake_root / "_state")
            self.assertFalse(res_absent["google_services_present"])
            self.assertEqual(
                res_absent["firebase_test_lab_project_id_source"],
                "expected_project_id_google_services_absent",
            )
            self.assertTrue(res_absent["firebase_test_lab_project_parity"])
            self.assertTrue(res_absent["deployment_files_ready"])

            # Present but mismatched google-services.json MUST still fail parity
            (fake_root / "app" / "google-services.json").write_text(
                json.dumps({"project_info": {"project_id": "wrong-project-id"}}),
                encoding="utf-8",
            )
            res_mismatch = audit_tier311_setup_readiness(repo_root=fake_root, state_dir=fake_root / "_state2")
            self.assertTrue(res_mismatch["google_services_present"])
            self.assertEqual(res_mismatch["firebase_test_lab_project_id_source"], "google_services_json")
            self.assertFalse(res_mismatch["firebase_test_lab_project_parity"])
            self.assertFalse(res_mismatch["deployment_files_ready"])


if __name__ == "__main__":
    unittest.main()

