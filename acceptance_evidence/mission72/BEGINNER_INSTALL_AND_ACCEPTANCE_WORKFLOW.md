# BIKASH AI STUDIO — Mission 72 Beginner-Friendly Android Installation & Acceptance Workflow

## Downloadable Verified Artifacts
Both verified APKs are staged in `acceptance_evidence/mission72/` (matching `app/build/outputs/apk/` byte-for-byte):
- **App APK:** `acceptance_evidence/mission72/BikashAIStudio-debug.apk` (`56,169,479` bytes / `53.57 MiB`)
  - SHA-256: `e9d16675324db5f5bd0710a19b6fb4e79fec11e84b79e7c760ad2b13b258341f`
- **Test APK:** `acceptance_evidence/mission72/BikashAIStudio-debug-androidTest.apk` (`961,478` bytes / `0.92 MiB`)
  - SHA-256: `173ff29b8f270cf3519798d00ea3d8bd7d20b62525fb3507a1ab789a53cb2740`
- **Checksums:** `acceptance_evidence/mission72/SHA256SUMS.txt`

> You can download these files directly from the AI Studio file explorer, or export the project / build APKs via the AI Studio **Settings** menu. **Never** install `.build-outputs/app-debug.apk` (stale, missing Mission 69 MP4).

## Step-by-Step Phone Installation (No Computer Needed)
1. Download **`BikashAIStudio-debug.apk`** onto your Android phone (Android 7.0 or newer; Android 11+ recommended).
2. Open your phone's **Files** / **My Files** app and go to **Downloads**.
3. Tap **`BikashAIStudio-debug.apk`**.
4. If Android asks, tap **Settings** → turn on **Allow from this source** (you can turn it back off afterward).
5. Tap **Install**. (If Google Play Protect warns about an unknown developer, that is normal for a personal debug APK — tap **Install anyway** only because you verified the SHA-256 above.)
6. Tap **Open** to launch **Bikash AI Studio**.

## Optional USB + Computer Verification Workflow (For Full Test Evidence)
1. On your phone: **Settings → About phone → tap "Build number" 7 times**.
2. Go to **Settings → System → Developer options → turn on USB debugging**.
3. Connect phone to your computer with a USB data cable and tap **Allow** on the phone popup.
4. Run these commands in a terminal:
   ```bash
   adb devices
   adb install -r acceptance_evidence/mission72/BikashAIStudio-debug.apk
   adb install -r acceptance_evidence/mission72/BikashAIStudio-debug-androidTest.apk
   adb shell am instrument -w -e class com.example.supremeceo42.Mission69GenuineFilmInstrumentedTest \
     com.aistudio.bikashcinema.kmp.test/androidx.test.runner.AndroidJUnitRunner
   adb logcat -d -s MediaCodec MPEG4Writer ExoPlayerImpl AndroidRuntime > m72_device_logcat.txt
   ```

## Firebase Debug SHA-1 Status (Google Sign-In)
- **Firebase Project:** `gen-lang-client-0423243904`
- **Package Name:** `com.aistudio.bikashcinema.kmp`
- **Debug APK Certificate SHA-1:** `17:78:49:4F:45:AE:8E:93:F9:7B:CA:1C:CE:FB:6C:11:84:B5:E0:C2`
- **Local Check Result:** **MATCH** — `app/google-services.json` already contains this exact Android OAuth SHA-1 fingerprint and a Web OAuth client entry.
- **Note:** Google Sign-In has **not** been tested on a real device yet. If you ever rebuild the APK on another PC or CI with a different debug keystore, add that new SHA-1 in Firebase Console → Project Settings → Your apps → `com.aistudio.bikashcinema.kmp` → Add fingerprint.

## Real-Device Acceptance Workflow (Complete in Order)
1. **Stage 1 — Install & Boot:** App installs cleanly, launches without crash, Room v40 opens with existing modules 1–69 intact.
2. **Stage 2 — Mission 69 Playback:** Open Mission 69 film (`adya_first_dawn_m69_genuine_ai_film.mp4`), confirm video (`1280×720`) + audible AAC audio play smoothly.
3. **Stage 3 — Controls & Completion:** Test Play → Pause → Resume → Seek forward/back → play to completion (`STATE_ENDED`).
4. **Stage 4 — Gallery Export & Reopen:** Export MP4 via MediaStore Gallery, verify it appears in phone Gallery/Photos, and play it in an independent player.
5. **Stage 5 — Video/Audio Render Health:** Export a short clip and verify `m72_device_logcat.txt` shows zero `E/MPEG4Writer: Already have codec specific data` and zero `E/MPEG4Writer: Stop() called but track is not started or stopped`.
6. **Stage 6 — Auth & Permissions:** Test Google Sign-In (optional), Camera/Notification permission grant & deny, and HTTPS connectivity.
7. **Stage 7 — Final Gate:** Save phone model, Android version, screenshots, instrumentation output, and logcat before changing `mission_69_genuine_ai_film_accepted` from `false` to `true`. Keep `ZERO_COST_CAP = ₹0.00`.
