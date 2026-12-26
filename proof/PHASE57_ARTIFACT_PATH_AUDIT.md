# PHASE 57 ARTIFACT PATH AUDIT & REPAIR

- **Workflow:** `.github/workflows/phase57-supreme-cloud-android-lab.yml`
- **Preservation:** Modules 1–69, Room Database v40, `com.aistudio.bikashcinema.kmp`, Firebase `gen-lang-client-0423243904`, genuine Mission 69 MP4 (`3,107,654 B`, SHA-256 `2a0272f04153d5d58d2b759e4d5da48d0d8786066620641957115c9a3d181ea4`), `ZERO_COST_CAP = ₹0.00`.
- **Status:** **`LIVE_VERIFIED = 0`** — workflow fixed locally; GitHub Actions rerun is **`BLOCKED`** from this container (no `.git`, `GITHUB_TOKEN`, or `gh` CLI).

## 1. Root Cause Fixed (Real `actions/upload-artifact@v4` Path Bug)
- **Before:** Job 1 uploaded `app/build/outputs/apk/debug/app-debug.apk` and `qa57-build/apk-metadata.json` together. `actions/upload-artifact@v4` preserves the lowest common ancestor (repo root), so downloads landed at `apk-artifact/app/build/outputs/apk/debug/app-debug.apk` and `apk-artifact/qa57-build/apk-metadata.json` — breaking `apk-artifact/app-debug.apk` and `apk-artifact/apk-metadata.json` in Jobs 6 & 7.
- **After:** Job 1 stages **`app-debug.apk`**, **`app-debug-androidTest.apk`**, and **`apk-metadata.json`** inside one flat directory **`qa57-build/`**, uploads `path: qa57-build/` as `bikash-ai-studio-phase57-debug-apk`, and uploads `path: qa57-build/app-debug-androidTest.apk` as `bikash-ai-studio-phase57-android-test-apk`.
- **Verification Added:**
  - Job 6 (Emulator): verifies `apk-artifact/app-debug.apk`, `apk-artifact/app-debug-androidTest.apk`, `apk-artifact/apk-metadata.json`, APK SHA-256 vs metadata, and Mission 69 MP4 SHA-256 before KVM probe & `adb install`.
  - Job 7 (Firebase Test Lab): verifies all three flat files + `test-apk-artifact/app-debug-androidTest.apk`, cross-checks both SHA-256s vs metadata, verifies bundle vs test artifact match, checks matching `apksigner` cert digests, preserves `id-token: write` (WIF/OIDC) and `billingEnabled == False` hard-stop.

## 2. Source Code & APK Verification
- **Staged APKs (`qa57-build/`):**
  - `app-debug.apk`: `60,910,951 B`, SHA-256 `32aa844d08919ae57f7d0744a2b41853a3df81f41e24afcb7d3c1a214aab1d01`
  - `app-debug-androidTest.apk`: `961,478 B`, SHA-256 `173ff29b8f270cf3519798d00ea3d8bd7d20b62525fb3507a1ab789a53cb2740`
  - Matching V2 signing cert SHA-256: `d5e5130c3bfe0fad904dfad73b444321a9c75ae33ca8d4408dbffa82d8ce5b97`
- **Component validation (`aapt2` + source):** `com.aistudio.bikashcinema.kmp/com.example.MainActivity`, intent extra `com.aistudio.bikashcinema.PHASE57_AUTO_RUN`, evidence file `qa57_ci_evidence.json`, instrumentation class `com.example.supremeceo42.Mission69GenuineFilmInstrumentedTest` (`targetPackage=com.aistudio.bikashcinema.kmp`, `AndroidJUnitRunner`).

## 3. Next Action
Push/sync the repaired workflow to GitHub (`main`) and run `.github/workflows/phase57-supreme-cloud-android-lab.yml` (with WIF secrets for Spark free-tier Firebase Test Lab). Do not mark `LIVE_VERIFIED` until genuine Android playback and Gallery reopen proof return from the run.
