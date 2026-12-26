"""Comprehensive automated unit & integration tests for Tier 2 Open-Source Cloud AI Worker."""

from __future__ import annotations

import struct
import sys
import tempfile
import unittest
from pathlib import Path

WORKER_ROOT = Path(__file__).resolve().parents[1]
if str(WORKER_ROOT) not in sys.path:
    sys.path.insert(0, str(WORKER_ROOT))

from app import Tier2WorkerService
from tier2_worker.auth import WorkerAuthenticator
from tier2_worker.gpu_detector import GpuAvailabilityDetector
from tier2_worker.models import Tier2JobStatus, Tier2TaskType, ZeroCostBudgetPolicy
from tier2_worker.queue_manager import FirestoreJobBridge
from tier2_worker.validators import validate_image_file, validate_mp4_file, validate_wav_file, verify_lipsync_consent


class Tier2CloudWorkerTestSuite(unittest.TestCase):
    def setUp(self) -> None:
        self._tmp = tempfile.TemporaryDirectory()
        self.state_dir = Path(self._tmp.name)
        self.valid_token = "bikash_tier2_secure_token_2026_alpha"
        self.auth = WorkerAuthenticator([self.valid_token])
        self.cpu_only_detector = GpuAvailabilityDetector(nvidia_smi_runner=lambda: (127, "nvidia-smi not found"))
        self.firestore_events = []
        self.bridge = FirestoreJobBridge(
            project_id="gen-lang-client-0423243904",
            database_id="ai-studio-android-bikashai-6062c703-d56a-4c1c-854d-b3915fea174a",
            publisher=lambda doc_path, rec: self.firestore_events.append((doc_path, rec)) or True,
        )
        self.service = Tier2WorkerService(
            state_dir=self.state_dir,
            authenticator=self.auth,
            gpu_detector=self.cpu_only_detector,
            budget_policy=ZeroCostBudgetPolicy(budget_cap_inr=0.0, actual_spent_inr=0.0),
            firestore_bridge=self.bridge,
        )

    def tearDown(self) -> None:
        self._tmp.cleanup()

    def test_01_health_endpoint_reports_honest_gpu_budget_and_5_cloud_providers(self) -> None:
        payload = self.service.health_payload()
        self.assertEqual(payload["status"], "HEALTHY")
        self.assertTrue(payload["auth_configured"])
        self.assertFalse(payload["gpu"]["gpu_available"])
        self.assertEqual(payload["budget"]["budget_cap_inr"], 0.0)
        self.assertEqual(payload["budget"]["actual_spent_inr"], 0.0)
        self.assertEqual(len(payload["models"]), 4)
        self.assertEqual(len(payload["cloud_gpu_providers"]), 5)
        provider_ids = {p["provider_id"] for p in payload["cloud_gpu_providers"]}
        self.assertEqual(
            provider_ids,
            {
                "hf_spaces_zerogpu",
                "kaggle_notebooks_gpu",
                "google_colab_free_gpu",
                "self_hosted_authorized_gpu",
                "free_credit_gpu_grants",
            },
        )

    def test_02_bearer_authentication_rejects_missing_placeholder_and_wrong_tokens(self) -> None:
        self.assertFalse(self.auth.verify_authorization_header(None).authenticated)
        self.assertFalse(self.auth.verify_authorization_header("Basic abc").authenticated)
        self.assertFalse(self.auth.verify_authorization_header("Bearer short").authenticated)
        self.assertFalse(self.auth.verify_authorization_header("Bearer wrong_token_00000000000000").authenticated)
        self.assertTrue(self.auth.verify_authorization_header(f"Bearer {self.valid_token}").authenticated)

        placeholder_auth = WorkerAuthenticator(["changeme", "1234567890123456"])
        self.assertFalse(placeholder_auth.is_configured)

    def test_03_gpu_detector_parses_real_nvidia_smi_and_never_fakes_missing_gpu(self) -> None:
        no_gpu = self.cpu_only_detector.detect()
        self.assertFalse(no_gpu.gpu_available)
        self.assertEqual(no_gpu.vram_free_mb, 0)

        sim_t4 = GpuAvailabilityDetector(nvidia_smi_runner=lambda: (0, "Tesla T4, 15360, 14800"))
        gpu = sim_t4.detect()
        self.assertTrue(gpu.gpu_available)
        self.assertEqual(gpu.gpu_name, "Tesla T4")
        self.assertEqual(gpu.vram_free_mb, 14800)

    def test_04_flux_image_job_reports_gpu_unavailable_with_tier1_fallback_and_syncs_firestore(self) -> None:
        res = self.service.submit_and_run(
            task_type=Tier2TaskType.IMAGE,
            model_id="flux_1_schnell",
            payload={"prompt": "Golden temple courtyard at dusk in Odisha", "width": 1024, "height": 576},
            project_id="proj_adya_01",
            user_id="uid_bikash_owner",
        )
        self.assertEqual(res["status"], Tier2JobStatus.GPU_UNAVAILABLE.value)
        self.assertEqual(res["fallback_recommendation"], "TIER1_GEMINI_OR_GALLERY_FALLBACK")
        self.assertEqual(res["actual_cost_inr"], 0.0)
        self.assertGreaterEqual(len(self.firestore_events), 2)
        self.assertTrue(self.firestore_events[-1][0].startswith("users/uid_bikash_owner/projects/proj_adya_01/generation_jobs/"))

    def test_05_ltx_and_wan21_video_jobs_refuse_fake_mp4_when_gpu_absent(self) -> None:
        ltx = self.service.submit_and_run(
            task_type=Tier2TaskType.VIDEO,
            model_id="ltx_video",
            payload={"prompt": "Slow dolly shot through misty forest", "duration_seconds": 4},
        )
        self.assertEqual(ltx["status"], Tier2JobStatus.GPU_UNAVAILABLE.value)
        self.assertIsNone(ltx["output_file_path"])
        self.assertEqual(ltx["fallback_recommendation"], "TIER1_KEN_BURNS_MEDIA3_FALLBACK")

        wan = self.service.submit_and_run(
            task_type=Tier2TaskType.VIDEO,
            model_id="wan_2_1_1_3b",
            payload={"prompt": "Hero walking on ancient fort wall", "duration_seconds": 4},
        )
        self.assertEqual(wan["status"], Tier2JobStatus.GPU_UNAVAILABLE.value)
        self.assertIsNone(wan["output_file_path"])

    def test_06_kokoro_tts_discloses_odia_fallback_and_validates_hindi_english(self) -> None:
        odia = self.service.submit_and_run(
            task_type=Tier2TaskType.VOICE,
            model_id="kokoro_tts",
            payload={"text": "ନମସ୍କାର ବିକାଶ AI ଷ୍ଟୁଡିଓ", "language": "or"},
        )
        self.assertEqual(odia["status"], Tier2JobStatus.GPU_UNAVAILABLE.value)
        self.assertEqual(odia["fallback_recommendation"], "TIER1_LOCAL_ANDROID_TTS_ODIA")
        self.assertIn("Odia", odia["error_message"])

        hindi = self.service.submit_and_run(
            task_type=Tier2TaskType.VOICE,
            model_id="kokoro_tts",
            payload={"text": "यह एक सिनेमा संवाद परीक्षण है।", "language": "hi"},
        )
        self.assertEqual(hindi["status"], Tier2JobStatus.GPU_UNAVAILABLE.value)
        self.assertEqual(hindi["fallback_recommendation"], "TIER1_LOCAL_ANDROID_TTS")

    def test_07_musetalk_enforces_mandatory_likeness_and_voice_consent(self) -> None:
        ok, msg = verify_lipsync_consent({"is_real_person_likeness": True, "likeness_consent_verified": False})
        self.assertFalse(ok)
        self.assertIn("CONSENT_REQUIRED", msg)

        blocked = self.service.submit_and_run(
            task_type=Tier2TaskType.LIP_SYNC,
            model_id="musetalk_lipsync",
            payload={
                "character_image_ref": "approved_char.png",
                "audio_ref": "dialogue.wav",
                "is_real_person_likeness": True,
                "likeness_consent_verified": False,
                "voice_consent_verified": False,
            },
        )
        self.assertIn(blocked["status"], {Tier2JobStatus.FAILED.value, Tier2JobStatus.RETRYING.value})
        self.assertIn("CONSENT_REQUIRED", blocked["error_message"])

        consented = self.service.submit_and_run(
            task_type=Tier2TaskType.LIP_SYNC,
            model_id="musetalk_lipsync",
            payload={
                "character_image_ref": "approved_char.png",
                "audio_ref": "dialogue.wav",
                "is_real_person_likeness": True,
                "likeness_consent_verified": True,
                "voice_consent_verified": True,
                "consent_reference_id": "CONSENT-OWNER-2026-01",
            },
        )
        self.assertEqual(consented["status"], Tier2JobStatus.GPU_UNAVAILABLE.value)

    def test_08_zero_cost_cap_blocks_paid_gpu_jobs_without_owner_approval(self) -> None:
        with self.assertRaises(PermissionError):
            self.service.submit_and_run(
                task_type=Tier2TaskType.VIDEO,
                model_id="ltx_video",
                payload={"prompt": "Expensive cloud render"},
                estimated_cost_inr=25.0,
            )

    def test_09_queue_pause_retry_crash_recovery_and_storage_path_confinement(self) -> None:
        queued = self.service.queue.enqueue_job(
            task_type=Tier2TaskType.IMAGE.value,
            model_id="flux_1_schnell",
            payload={"prompt": "Epic palace shot"},
        )
        paused = self.service.queue.pause_job(queued.job_id)
        self.assertEqual(paused.status, Tier2JobStatus.PAUSED.value)

        retried = self.service.queue.retry_job(queued.job_id)
        self.assertEqual(retried.status, Tier2JobStatus.GPU_UNAVAILABLE.value)

        # Simulate crash with orphaned RUNNING job on disk -> reload must recover to RETRYING
        retried.status = Tier2JobStatus.RUNNING.value
        self.service.queue._persist_locked()
        reloaded = Tier2WorkerService(
            state_dir=self.state_dir,
            authenticator=self.auth,
            gpu_detector=self.cpu_only_detector,
        )
        recovered_job = reloaded.queue.get_job(queued.job_id)
        self.assertIsNotNone(recovered_job)
        self.assertEqual(recovered_job.status, Tier2JobStatus.RETRYING.value)

        # Path traversal confinement
        with self.assertRaises(ValueError):
            self.service.queue.storage.resolve_safe_path("../../etc/passwd")

    def test_10_binary_validators_reject_dummy_files_and_accept_valid_headers(self) -> None:
        bad_mp4 = self.state_dir / "fake.mp4"
        bad_mp4.write_bytes(b"NOT_AN_MP4" * 100)
        self.assertFalse(validate_mp4_file(bad_mp4).valid)

        good_mp4 = self.state_dir / "real_header.mp4"
        good_mp4.write_bytes(b"\x00\x00\x00\x18ftypisom\x00\x00\x02\x00isomiso2" + b"\x00" * 600)
        self.assertTrue(validate_mp4_file(good_mp4).valid)

        good_png = self.state_dir / "valid.png"
        ihdr = b"\x00\x00\x00\x0dIHDR" + struct.pack(">II", 512, 512) + b"\x08\x02\x00\x00\x00"
        good_png.write_bytes(b"\x89PNG\r\n\x1a\n" + ihdr + b"\x00" * 64)
        self.assertTrue(validate_image_file(good_png).valid)

        good_wav = self.state_dir / "valid.wav"
        wav_header = (
            b"RIFF"
            + struct.pack("<I", 44)
            + b"WAVEfmt "
            + struct.pack("<IHHIIHH", 16, 1, 1, 24000, 48000, 2, 16)
            + b"data"
            + struct.pack("<I", 8)
            + b"\x00" * 8
        )
        good_wav.write_bytes(wav_header)
        self.assertTrue(validate_wav_file(good_wav).valid)

    def test_11_tier21_free_gpu_discovery_distinguishes_persistent_vs_temporary_endpoints(self) -> None:
        from deploy.startup_check import run_preflight_audit

        audit = run_preflight_audit(state_dir=self.state_dir)
        self.assertEqual(audit["budget_cap_inr"], 0.0)
        self.assertEqual(audit["actual_spent_inr"], 0.0)
        matrix = {row["provider_id"]: row for row in audit["discovery_matrix"]}
        self.assertEqual(len(matrix), 5)
        self.assertTrue(matrix["hf_spaces_zerogpu"]["persistent_https_endpoint"])
        self.assertTrue(matrix["free_credit_gpu_grants"]["persistent_https_endpoint"])
        self.assertTrue(matrix["self_hosted_authorized_gpu"]["persistent_https_endpoint"])
        # Must NEVER claim temporary notebook sessions provide permanent HTTPS endpoints
        self.assertFalse(matrix["kaggle_notebooks_gpu"]["persistent_https_endpoint"])
        self.assertFalse(matrix["google_colab_free_gpu"]["persistent_https_endpoint"])
        self.assertIn("Gradio", matrix["hf_spaces_zerogpu"]["deployment_method"])

    def test_12_tier21_real_model_verification_runner_never_fakes_unconfigured_and_validates_binaries(self) -> None:
        import json as _json
        from tier2_worker.live_verifier import RealModelVerificationRunner

        # Unconfigured -> OWNER_SETUP_REQUIRED, zero fake LIVE VERIFIED claims
        unconfigured = RealModelVerificationRunner("", "", self.state_dir / "verify_empty")
        empty_report = unconfigured.run_all_checks()
        self.assertEqual(empty_report["deployment_status"], "OWNER_SETUP_REQUIRED")
        self.assertTrue(all(c["status"] == "OWNER_SETUP_REQUIRED" for c in empty_report["checks"]))

        # Live verified HTTP mock proving real PNG/MP4/WAV header validation + MuseTalk consent guard
        valid_png = b"\x89PNG\r\n\x1a\n" + b"\x00\x00\x00\x0dIHDR" + struct.pack(">II", 512, 512) + b"\x08\x02\x00\x00\x00" + b"\x00" * 64
        valid_mp4 = b"\x00\x00\x00\x18ftypisom\x00\x00\x02\x00isomiso2" + b"\x00" * 600
        valid_wav = (
            b"RIFF"
            + struct.pack("<I", 44)
            + b"WAVEfmt "
            + struct.pack("<IHHIIHH", 16, 1, 1, 24000, 48000, 2, 16)
            + b"data"
            + struct.pack("<I", 8)
            + b"\x00" * 8
        )

        def fake_https(method: str, url: str, headers: dict, body: bytes | None) -> tuple[int, bytes]:
            self.assertEqual(headers.get("Authorization"), f"Bearer {self.valid_token}")
            if url.endswith("/v1/generate/image"):
                return 200, _json.dumps({"job_id": "img1", "status": "COMPLETED"}).encode()
            if url.endswith("/v1/generate/video"):
                return 200, _json.dumps({"job_id": "vid1", "status": "COMPLETED"}).encode()
            if url.endswith("/v1/generate/voice"):
                return 200, _json.dumps({"job_id": "wav1", "status": "COMPLETED"}).encode()
            if url.endswith("/v1/jobs/img1/result"):
                return 200, valid_png
            if url.endswith("/v1/jobs/vid1/result"):
                return 200, valid_mp4
            if url.endswith("/v1/jobs/wav1/result"):
                return 200, valid_wav
            return 404, b"{}"

        runner = RealModelVerificationRunner(
            "https://bikash-tier2.hf.space",
            self.valid_token,
            self.state_dir / "verify_live",
            http_requester=fake_https,
        )
        report = runner.run_all_checks(musetalk_consent_ref=None)
        self.assertEqual(report["deployment_status"], "LIVE VERIFIED")
        by_type = {c["task_type"]: c for c in report["checks"]}
        self.assertEqual(by_type["IMAGE"]["status"], "LIVE VERIFIED")
        self.assertEqual(by_type["VIDEO"]["status"], "LIVE VERIFIED")
        self.assertEqual(by_type["VOICE"]["status"], "LIVE VERIFIED")
        self.assertEqual(by_type["LIP_SYNC"]["status"], "OWNER_SETUP_REQUIRED")
        self.assertTrue((self.state_dir / "verify_live" / "live_verification_report.json").exists())

    def test_13_firestore_bridge_builds_named_database_rest_url_and_typed_fields(self) -> None:
        job = self.service.queue.enqueue_job(
            task_type=Tier2TaskType.VOICE.value,
            model_id="kokoro_tts",
            payload={"text": "Namaste", "language": "hi"},
            project_id="proj_adya_01",
            user_id="uid_bikash_owner",
        )
        url = self.bridge.firestore_rest_url_for(job)
        self.assertIn("ai-studio-android-bikashai-6062c703-d56a-4c1c-854d-b3915fea174a", url)
        self.assertIn("users/uid_bikash_owner/projects/proj_adya_01/generation_jobs/", url)
        fields = self.bridge.to_firestore_fields(job)["fields"]
        self.assertEqual(fields["tier"]["stringValue"], "TIER_2_CLOUD_GPU")
        self.assertEqual(fields["actualCostInr"]["doubleValue"], 0.0)

    def test_14_forensic_validators_extract_png_dims_mp4_codec_duration_and_wav_duration(self) -> None:
        mp4_path = self.state_dir / "forensic.mp4"
        # Minimal valid ftyp + mvhd (version 0, timescale=1000, duration=4000 -> 4.0s) + avc1 + mp4a markers
        mvhd = b"\x00\x00\x00\x20mvhd" + b"\x00\x00\x00\x00" + b"\x00" * 8 + struct.pack(">II", 1000, 4000)
        mp4_path.write_bytes(b"\x00\x00\x00\x18ftypisom\x00\x00\x02\x00isom" + mvhd + b"avc1mp4a" + b"\x00" * 520)
        mp4_res = validate_mp4_file(mp4_path)
        self.assertTrue(mp4_res.valid)
        self.assertEqual(mp4_res.duration_seconds, 4.0)
        self.assertIn("H.264/avc1", mp4_res.codec_summary or "")
        self.assertIn("AAC/mp4a", mp4_res.codec_summary or "")

        wav_path = self.state_dir / "forensic.wav"
        # 24000Hz mono 16-bit -> byte_rate=48000 -> 48000 bytes PCM = 1.0s
        pcm = b"\x00" * 48000
        wav_bytes = (
            b"RIFF"
            + struct.pack("<I", 36 + len(pcm))
            + b"WAVEfmt "
            + struct.pack("<IHHIIHH", 16, 1, 1, 24000, 48000, 2, 16)
            + b"data"
            + struct.pack("<I", len(pcm))
            + pcm
        )
        wav_path.write_bytes(wav_bytes)
        wav_res = validate_wav_file(wav_path)
        self.assertTrue(wav_res.valid)
        self.assertEqual(wav_res.duration_seconds, 1.0)
        self.assertEqual(wav_res.sample_rate_hz, 24000)

    def test_15_csprng_token_generator_and_best_zero_cost_gpu_selector(self) -> None:
        from tier2_worker.credential_setup import (
            generate_secure_bearer_token,
            mask_token_for_display,
            select_best_zero_cost_gpu_option,
        )

        tok1 = generate_secure_bearer_token()
        tok2 = generate_secure_bearer_token()
        self.assertNotEqual(tok1, tok2)
        self.assertGreaterEqual(len(tok1), 40)
        self.assertTrue(WorkerAuthenticator([tok1]).verify_authorization_header(f"Bearer {tok1}").authenticated)
        self.assertNotIn(tok1, mask_token_for_display(tok1))

        selection = select_best_zero_cost_gpu_option(self.cpu_only_detector.detect())
        self.assertEqual(selection["budget_cap_inr"], 0.0)
        self.assertTrue(selection["persistent_https_endpoint"])
        self.assertEqual(selection["deployment_status"], "OWNER_SETUP_REQUIRED")
        self.assertIn("kaggle_notebooks_gpu", selection["temporary_experiment_only_options"])
        self.assertIn("google_colab_free_gpu", selection["temporary_experiment_only_options"])

    def test_16_phase23_preflight_models_readiness_and_musetalk_weights_inspection(self) -> None:
        import os
        from deploy.startup_check import run_preflight_audit
        from tier2_worker.model_adapters import MuseTalkLipSyncAdapter

        audit = run_preflight_audit(state_dir=self.state_dir)
        readiness = {m["adapter_id"]: m for m in audit["models_readiness"]}
        self.assertEqual(
            set(readiness.keys()),
            {"flux_1_schnell", "ltx_video_and_wan21", "kokoro_tts", "musetalk_lipsync"},
        )
        self.assertFalse(readiness["flux_1_schnell"]["runtime_ready"])
        self.assertEqual(readiness["ltx_video_and_wan21"]["task_type"], "VIDEO")
        self.assertEqual(readiness["musetalk_lipsync"]["task_type"], "LIP_SYNC")

        # Verify MuseTalk weights directory check is honest both when absent and when missing dir is configured
        adapter = MuseTalkLipSyncAdapter()
        prev = os.environ.get("MUSETALK_WEIGHTS_DIR")
        try:
            os.environ["MUSETALK_WEIGHTS_DIR"] = str(self.state_dir / "nonexistent_weights")
            sim_gpu = GpuAvailabilityDetector(nvidia_smi_runner=lambda: (0, "Tesla T4, 15360, 14800")).detect()
            st = adapter.inspect_status(sim_gpu)
            self.assertFalse(st.runtime_ready)
            self.assertFalse(st.weights_cached)
            self.assertIn("MUSETALK_WEIGHTS_DIR", st.detail_message)
        finally:
            if prev is None:
                os.environ.pop("MUSETALK_WEIGHTS_DIR", None)
            else:
                os.environ["MUSETALK_WEIGHTS_DIR"] = prev

    def test_17_hf_token_resolution_and_permission_error_formatting(self) -> None:
        import os
        from tier2_worker.model_adapters import _format_hf_permission_error, _resolve_hf_token

        prev = os.environ.get("HF_TOKEN")
        try:
            os.environ.pop("HF_TOKEN", None)
            self.assertIsNone(_resolve_hf_token())

            os.environ["HF_TOKEN"] = "   "
            self.assertIsNone(_resolve_hf_token())

            sample_secret = "hf_sample_read_only_token_value_12345"
            os.environ["HF_TOKEN"] = f"  {sample_secret}  "
            self.assertEqual(_resolve_hf_token(), sample_secret)

            msg_403 = _format_hf_permission_error("FLUX.1-schnell", RuntimeError("403 Client Error: GatedRepoError"))
            self.assertIn("HF_TOKEN", msg_403)
            self.assertIn("401/403", msg_403)
            self.assertNotIn(sample_secret, msg_403)

            msg_other = _format_hf_permission_error("ltx_video", RuntimeError("CUDA out of memory"))
            self.assertIn("CUDA out of memory", msg_other)
        finally:
            if prev is None:
                os.environ.pop("HF_TOKEN", None)
            else:
                os.environ["HF_TOKEN"] = prev

    def test_18_fastapi_request_models_defined_at_module_scope(self) -> None:
        """Regression guard for Phase 57 Run #27: future annotations + local Pydantic models crash FastAPI import."""
        import ast
        from pathlib import Path

        app_path = Path(__file__).resolve().parents[1] / "app.py"
        tree = ast.parse(app_path.read_text(encoding="utf-8"), filename=str(app_path))

        module_level_classes: set[str] = set()
        for node in tree.body:
            if isinstance(node, ast.ClassDef):
                module_level_classes.add(node.name)
            elif isinstance(node, ast.Try):
                for sub in node.body:
                    if isinstance(sub, ast.ClassDef):
                        module_level_classes.add(sub.name)

        required_models = {"GenerationRequest", "OttPackageRequest", "OttTokenRequest"}
        self.assertTrue(
            required_models.issubset(module_level_classes),
            f"Missing module-scope FastAPI request models: {required_models - module_level_classes}",
        )

        # Ensure create_app() does not declare any local class referenced as a route annotation
        create_app_fn = next(
            (n for n in tree.body if isinstance(n, ast.FunctionDef) and n.name == "create_app"),
            None,
        )
        self.assertIsNotNone(create_app_fn)
        local_classes: set[str] = set()
        referenced_annotations: set[str] = set()
        for node in ast.walk(create_app_fn):
            if isinstance(node, ast.ClassDef):
                local_classes.add(node.name)
            elif isinstance(node, ast.FunctionDef) and node is not create_app_fn:
                for arg in list(node.args.args) + list(node.args.kwonlyargs):
                    if arg.annotation is not None:
                        for sub in ast.walk(arg.annotation):
                            if isinstance(sub, ast.Name):
                                referenced_annotations.add(sub.id)
        shadowed = local_classes & referenced_annotations
        self.assertEqual(
            shadowed,
            set(),
            f"Local classes inside create_app() cannot be resolved under future annotations: {shadowed}",
        )


if __name__ == "__main__":
    unittest.main()
