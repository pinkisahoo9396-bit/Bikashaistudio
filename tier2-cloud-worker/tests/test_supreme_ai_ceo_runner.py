"""Unit tests for the unified Supreme AI CEO autonomous runner."""

from __future__ import annotations

import json
import sys
import tempfile
import unittest
from pathlib import Path

DEPLOY_DIR = Path(__file__).resolve().parents[1] / "deploy"
if str(DEPLOY_DIR) not in sys.path:
    sys.path.insert(0, str(DEPLOY_DIR))

import supreme_ai_ceo_runner as runner  # noqa: E402


class TestSupremeAiCeoRunner(unittest.TestCase):
    def test_audit_google_colab_validates_real_notebook(self) -> None:
        res = runner.audit_google_colab()
        self.assertTrue(res["notebook_exists"])
        self.assertEqual(res["cell_count"], 8)
        self.assertTrue(all(res["checks"].values()))
        self.assertIn(res["status"], ("OWNER_SETUP_REQUIRED", "LIVE_VERIFIED"))

    def test_audit_github_workflows_verifies_oidc_and_billing_guards(self) -> None:
        res = runner.audit_github_workflows()
        self.assertEqual(res["status"], "CONFIGURED")
        self.assertTrue(res["ftl_workflows_hardened"])
        self.assertEqual(len(res["ftl_workflow_audits"]), 4)

    def test_audit_google_cloud_hard_stops_without_credentials(self) -> None:
        res = runner.audit_google_cloud(env={})
        self.assertEqual(res["status"], "OWNER_SETUP_REQUIRED")
        self.assertEqual(res["billing_enabled_status"], "UNKNOWN_NO_GCP_AUTH_HARD_STOPPED")
        self.assertFalse(res["paid_billing_allowed"])
        self.assertEqual(res["zero_cost_cap_inr"], 0.0)

    def test_audit_firebase_detects_open_allow_true_rule(self) -> None:
        with tempfile.TemporaryDirectory() as td:
            tmp = Path(td)
            bad_rules = tmp / "firestore.rules"
            bad_rules.write_text(
                "rules_version = '2';\nmatch /x/{id} { allow read, write: if true; }\n",
                encoding="utf-8",
            )
            res = runner.audit_firebase_and_rules(firestore_rules_path=bad_rules)
            self.assertEqual(res["status"], "FAILED")
            self.assertEqual(res["firestore_open_allow_true_lines"], [2])

    def test_audit_firebase_absent_google_services_reports_owner_setup_required(self) -> None:
        with tempfile.TemporaryDirectory() as td:
            missing_gs = Path(td) / "google-services.json"
            res = runner.audit_firebase_and_rules(google_services_path=missing_gs)
            self.assertEqual(res["status"], "OWNER_SETUP_REQUIRED")
            self.assertFalse(res["google_services_present"])
            self.assertTrue(res["firestore_default_deny_present"])
            self.assertEqual(res["firestore_open_allow_true_lines"], [])
            self.assertFalse(res["secrets_exposed"])

    def test_audit_firebase_wrong_project_or_malformed_json_reports_failed(self) -> None:
        with tempfile.TemporaryDirectory() as td:
            tmp = Path(td)
            bad_gs = tmp / "google-services.json"
            bad_gs.write_text("{not valid json", encoding="utf-8")
            self.assertEqual(runner.audit_firebase_and_rules(google_services_path=bad_gs)["status"], "FAILED")

            wrong_proj = tmp / "wrong-project.json"
            wrong_proj.write_text(
                json.dumps(
                    {
                        "project_info": {"project_id": "remixed-project-id"},
                        "client": [
                            {
                                "client_info": {"android_client_info": {"package_name": runner.EXPECTED_PACKAGE_NAME}},
                                "oauth_client": [{"client_type": 3}],
                            }
                        ],
                    }
                ),
                encoding="utf-8",
            )
            self.assertEqual(runner.audit_firebase_and_rules(google_services_path=wrong_proj)["status"], "FAILED")

    def test_audit_firebase_and_governance_pass_on_real_repo(self) -> None:
        fb = runner.audit_firebase_and_rules()
        expected_status = "CONFIGURED" if runner.DEFAULT_GOOGLE_SERVICES.exists() else "OWNER_SETUP_REQUIRED"
        self.assertEqual(fb["status"], expected_status)
        self.assertTrue(fb["firestore_default_deny_present"])
        self.assertEqual(fb["firestore_open_allow_true_lines"], [])
        self.assertFalse(fb["secrets_exposed"])

        gov = runner.audit_governance_and_preservation()
        self.assertEqual(gov["status"], "CONFIGURED")
        self.assertTrue(gov["room_db_version_40_preserved"])
        self.assertEqual(len(gov["modules_preserved"]), 5)

    def test_mission69_never_accepts_without_real_device_evidence(self) -> None:
        res = runner.audit_mission69_gate(
            real_device_playback_verified=False,
            gallery_export_reopen_verified=False,
        )
        self.assertFalse(res["MISSION_69_ACCEPTED"])
        if runner.DEFAULT_STAGED_APP_APK.exists():
            self.assertTrue(res["embedded_mp4_matches_expected"])
            self.assertTrue(res["sha256sums_verified"])
        else:
            self.assertEqual(res["status"], "FAILED")

    def test_unified_runner_writes_secret_free_report_with_zero_failures(self) -> None:
        with tempfile.TemporaryDirectory() as td:
            out = Path(td) / "unified.json"
            report = runner.run_unified_supreme_ai_ceo(output_path=out)
            self.assertTrue(out.exists())
            parsed = json.loads(out.read_text(encoding="utf-8"))
            self.assertEqual(parsed["summary"]["total_departments"], 9)
            dep_map = {d["department"]: d for d in parsed["departments"]}
            self.assertEqual(dep_map["movie_transformation_m73_gate"]["status"], "CONFIGURED")
            self.assertEqual(dep_map["missutoox75_and_samyam_brain_gate"]["status"], "CONFIGURED")
            if runner.DEFAULT_STAGED_APP_APK.exists():
                self.assertEqual(parsed["summary"]["failed_count"], 0)
            self.assertFalse(parsed["summary"]["MISSION_69_ACCEPTED"])
            self.assertFalse(parsed["secrets_exposed"])
            self.assertEqual(report["summary"]["actual_cost_inr"], 0.0)


if __name__ == "__main__":
    unittest.main()
