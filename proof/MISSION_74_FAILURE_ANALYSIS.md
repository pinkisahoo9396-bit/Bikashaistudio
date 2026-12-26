# BIKASH AI STUDIO — MISSION 74 FAILURE ANALYSIS

**Workflow:** `.github/workflows/zero-cost-resource-rotation-mission69.yml`  
**Target Run:** `#9` (Commit `7c6425b`)  
**Target Step:** `Run Zero-Cost Resource Router & Tier-2 Unit Tests`  
**Status:** Local code & workflow repaired and verified (`38/38` Python tests PASS); remote GitHub re-run pending push  
**LIVE_VERIFIED:** `0` (`mission_69_genuine_ai_film_accepted = false`)  
**ZERO_COST_CAP:** `₹0.00` (actual spend `₹0.00`)

---

## 1. Remote Log Access Notice (Honest Boundary)

This container has no `.git` repository, `GITHUB_TOKEN`, `GH_TOKEN`, or `gh` CLI. The exact remote stdout/stderr log for GitHub Actions Run `#9` (`7c6425b`) cannot be downloaded here, and no remote log lines are fabricated.

---

## 2. Findings & Root Causes

1. **Confirmed failure cause in commit `7c6425b`:** Invalid action tags `actions/checkout@v7`, `actions/setup-python@v7`, and `actions/upload-artifact@v7` (already updated locally to `@v4` / `@v5` in Mission 72; must be pushed to `main`).
2. **Additional workflow bug fixed in Mission 74 (`actions/upload-artifact@v4`):** Job 1 uploaded 3 files from different directories, preserving nested paths inside the artifact zip and breaking Job 3's flat `verified-artifacts/app-debug.apk` lookup. Job 1 now stages all 3 files in a flat `verified-artifacts/` directory with existence guards in both Job 1 and Job 3.
3. **Additional security gate added & verified in Mission 74:** Added `apksigner` V2 signing-certificate SHA-256 matching between `app-debug.apk` and `app-debug-androidTest.apk` using `awk '/SHA-256 digest:/ {print $NF; exit}'` (live verification caught that `awk -F': ' $2` returned the label string instead of the hex digest — fixed before finishing).
4. **Python test step diagnostics:** Added `set -euo pipefail`, `python3 --version`, and honest `ffmpeg` availability reporting without skipping failing tests.

---

## 3. Zero-Cost Resource Router & Tier-2 Test Verification

- **Router GPU discovery:** Verified non-fatal when cloud GPU services are unavailable (`OWNER_SETUP_REQUIRED` -> rotates `hf_spaces_zerogpu` → `kaggle_notebooks_gpu` → `google_colab_free_gpu` → `local_ffmpeg_media3_room` at `₹0.00`, `bypass_or_fake_accounts_used = false`).
- **Router CLI (`--strict-apk-gate`):** `EXIT_CODE=0`, `apk_mp4_gate_passed = true`, `test_apk_verified = true`, `signature_v2_verified = true`, `ftl_dispatch_allowed = false`, `actual_cost_inr = 0.0`.
- **Bundle build:** `BIKASH_TIER2_HF_ZEROGPU_SPACE_BUNDLE.zip` (`124,146 B`, SHA-256 `e6eabb3c9f13917dfacd7458cc0d1afe54e4d6047a56b56f1dd34a4fffa61750`).
- **Python `unittest` (exact 5 suites from workflow):** **`38/38 OK`** in `25.610s` (`EXIT_CODE=0`, `0` skipped locally, `Python 3.11.2`, no `fastapi`/`uvicorn`/`pydantic` required).
  - `test_zero_cost_resource_router.py`: `7/7 OK`
  - `test_mission69_acceptance.py`: `2/2 OK`
  - `test_mission69_auto_activator.py`: `5/5 OK`
  - `test_supreme_ai_ceo_runner.py`: `7/7 OK`
  - `test_tier2_worker.py`: `17/17 OK`
- **Workflow structural audit:** `0` tabs, `0` invalid `@v7` tags, `path: verified-artifacts/`, `id-token: write`, `GCP_WORKLOAD_IDENTITY_PROVIDER`, and `billingEnabled == False` hard-stop intact.

---

## 4. Node.js 20 Deprecation Review

Verified working action tags are preserved (`checkout@v4`, `setup-python@v5`, `setup-java@v5`, `setup-gradle@v4`, `upload-artifact@v4`, `download-artifact@v4`, `google-github-actions/auth@v2`, `setup-gcloud@v2`). Unverified future major tags were not guessed to avoid repeating the `@v7` outage.

---

## 5. Preserved Artifacts & Hashes

| Artifact | Size | SHA-256 |
|---|---|---|
| `app/build/outputs/apk/debug/app-debug.apk` | `60,910,951 B` | `32aa844d08919ae57f7d0744a2b41853a3df81f41e24afcb7d3c1a214aab1d01` |
| `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk` | `961,478 B` | `173ff29b8f270cf3519798d00ea3d8bd7d20b62525fb3507a1ab789a53cb2740` |
| `app/src/main/assets/mission69/adya_first_dawn_m69_genuine_ai_film.mp4` | `3,107,654 B` | `2a0272f04153d5d58d2b759e4d5da48d0d8786066620641957115c9a3d181ea4` |
| Shared V2 Signing Certificate | — | `d5e5130c3bfe0fad904dfad73b444321a9c75ae33ca8d4408dbffa82d8ce5b97` |

Modules 1–69, Room Database v40, Firebase project `gen-lang-client-0423243904`, `com.aistudio.bikashcinema.kmp`, and `billingEnabled == False` hard-stop are all preserved. Stale `.build-outputs/app-debug.apk` (`45,544,200 B`) remains excluded.

---

## 6. Remaining External Steps

1. Push local workflow fixes to GitHub `main` and re-run `Zero-Cost Resource Rotation & Mission 69 Real Device Test`.
2. Add GitHub Secrets `GCP_WORKLOAD_IDENTITY_PROVIDER` and `GCP_SERVICE_ACCOUNT` (WIF/OIDC preferred).
3. Confirm Spark plan (`billingEnabled == False`) before dispatching Firebase Test Lab.
4. Keep **`LIVE_VERIFIED = 0`** until real remote Android execution, playback, and Gallery export evidence are collected.
