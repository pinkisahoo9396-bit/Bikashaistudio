# BIKASH AI STUDIO — Mission 71 Owner Installation & Real-Device Acceptance Guide

## 1. Use ONLY the Verified Debug APK
- **App APK:** `app/build/outputs/apk/debug/app-debug.apk`
  - **Size:** `48,784,657` bytes (`46.52 MiB`)
  - **SHA-256:** `0094b73187dcc4c901609e88f87a86cd0eecba5d1b4dabd94b57a18b018332ab`
  - **Package:** `com.aistudio.bikashcinema.kmp` (`versionCode = 1`, `versionName = "1.0"`)
  - **Compatibility:** Android 7.0+ (`minSdk = 24`) through Android 16 (`targetSdk = 36`), ABIs: `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`
  - **Signing:** APK Signature Scheme v2 verified (`CN=Android Debug, O=Android, C=US`, cert SHA-256 `d5e5130c3bfe0fad904dfad73b444321a9c75ae33ca8d4408dbffa82d8ce5b97`)
  - **Embedded Mission 69 MP4:** `assets/mission69/adya_first_dawn_m69_genuine_ai_film.mp4` (`3,107,654` bytes, uncompressed, SHA-256 `2a0272f04153d5d58d2b759e4d5da48d0d8786066620641957115c9a3d181ea4`)
- **Matching Instrumentation Test APK:** `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk`
  - **Size:** `961,478` bytes
  - **SHA-256:** `173ff29b8f270cf3519798d00ea3d8bd7d20b62525fb3507a1ab789a53cb2740`
  - **Test Package:** `com.aistudio.bikashcinema.kmp.test` (same V2 debug signer)
- **Do NOT install:** `.build-outputs/app-debug.apk` (`45,544,200` bytes, SHA-256 `abe2fad1...`) — it is stale and missing the Mission 69 MP4 asset.

## 2. Owner Installation Steps (₹0.00)

### Option A — Direct Phone Install
1. Copy `app/build/outputs/apk/debug/app-debug.apk` to your Android phone (Android 7.0+ / recommended Android 11+).
2. Verify SHA-256 matches `0094b73187dcc4c901609e88f87a86cd0eecba5d1b4dabd94b57a18b018332ab` before installing.
3. Open the APK from the phone's Files app and allow **Install unknown apps** for that app temporarily.
4. Launch **Bikash AI Studio** from the home screen.

### Option B — USB + ADB (Recommended for Full Evidence & Automated Instrumentation Tests)
1. On the phone: enable **Settings → About phone → tap Build number 7 times**, then enable **Developer options → USB debugging**.
2. Connect via USB, accept the RSA fingerprint prompt, and verify on your computer:
   ```bash
   adb devices
   ```
3. Verify APK hashes locally:
   ```bash
   sha256sum app/build/outputs/apk/debug/app-debug.apk
   sha256sum app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
   ```
4. Install both APKs:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
   ```
5. Run the genuine Mission 69 instrumentation suite:
   ```bash
   adb shell am instrument -w -e class com.example.supremeceo42.Mission69GenuineFilmInstrumentedTest \
     com.aistudio.bikashcinema.kmp.test/androidx.test.runner.AndroidJUnitRunner
   ```
6. Capture runtime evidence (device info + logcat):
   ```bash
   adb shell getprop ro.product.model
   adb shell getprop ro.build.version.release
   adb logcat -d -s MediaCodec MPEG4Writer ExoPlayerImpl AndroidRuntime > device_logcat.txt
   ```

## 3. Real-Device Acceptance Checklist
Record **PASS / FAIL** with screenshot or logcat proof for every item:
- [ ] Clean install & cold app launch (no crash, Room v40 initializes without data loss)
- [ ] Mission 69 MP4 asset extracted with exact size (`3,107,654` bytes) and SHA-256 (`2a0272f0...1ea4`)
- [ ] ExoPlayer initializes with valid H.264 video (`1280×720`) and AAC audio (`48 kHz` stereo)
- [ ] Video renders smoothly and audio plays audibly without stutter/errors
- [ ] Play / Pause / Resume / Seek controls respond accurately
- [ ] Playback reaches completion (`STATE_ENDED`) cleanly
- [ ] MediaStore Gallery export succeeds (Scoped Storage on Android 10+, `WRITE_EXTERNAL_STORAGE` only on API ≤ 28)
- [ ] Exported MP4 exists in Gallery, preserves SHA-256 integrity, and opens/plays in an independent player
- [ ] Video/audio export check: no `E/MPEG4Writer: Already have codec specific data` or `E/MPEG4Writer: Stop() called but track is not started or stopped` in logcat
- [ ] Camera (`CAMERA`) and notification (`POST_NOTIFICATIONS`) runtime prompts handle grant & deny gracefully
- [ ] HTTPS-only networking works (`usesCleartextTraffic=false`) and Google Sign-In/Firestore (if tested) authenticates against `gen-lang-client-0423243904`
- [ ] Modules 1–69 navigation, PaAbXstreem, and MISS U TOO X isolation remain intact

## 4. Remaining External Setup Requirements (No Paid Billing)
- Attach a physical Android device via USB/ADB, **or** configure keyless GitHub OIDC + GCP Workload Identity Federation (`GCP_WORKLOAD_IDENTITY_PROVIDER`, `GCP_SERVICE_ACCOUNT`) for Firebase Test Lab Spark (`billingEnabled == false`, enable `testing.googleapis.com` and `toolresults.googleapis.com`).
- Confirm debug SHA-1 fingerprint matches the Android OAuth client in Firebase project `gen-lang-client-0423243904` for Google Sign-In.
- Release keystore (`my-upload-key.jks`) is **not** needed for debug device testing; it is required only later for Google Play release uploads.
- `NVD_API_KEY` is needed only if running the OWASP dependency audit (`:auditTestDependencies`).
- Keep `mission_69_genuine_ai_film_accepted = false` and `ZERO_COST_CAP = ₹0.00` until real-device logs and screenshots pass.
