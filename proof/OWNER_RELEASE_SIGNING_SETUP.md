# Owner Release Signing Setup Guide (Play Store Ready)

> **Security Rule (CRITICAL):** Never commit `my-upload-key.jks`, any `*.jks` / `*.keystore` file, `STORE_PASSWORD`, or `KEY_PASSWORD` to GitHub, paste them into public prompts/chat, or email them unencrypted. `.gitignore` now explicitly ignores `*.jks`, `*.keystore`, `my-upload-key.jks`, `keystore.properties`, and `.env`.

## Current Verified Build Parity
- `applicationId`: `com.aistudio.bikashcinema.kmp` (**identical** in Debug & Release merged manifests)
- `versionCode`: `1` / `versionName`: `1.0` (**identical** in Debug & Release merged manifests; increment `versionCode` for every future Play Console upload)
- `minSdk`: `24` | `targetSdk`: `36` | `compileSdk`: `36`
- `release` build config in `app/build.gradle.kts` (unmodified):
  - `KEYSTORE_PATH` (defaults to `<rootDir>/my-upload-key.jks`)
  - `STORE_PASSWORD` (environment variable)
  - `keyAlias = "upload"`
  - `KEY_PASSWORD` (environment variable)

## Option A — Secure Local Signing (Recommended for Play App Signing)
1. **Generate Upload Keystore ONCE** on your private computer (store an encrypted offline backup + write down passwords in a password manager):
   ```bash
   keytool -genkeypair -v -keystore ~/secure-keys/my-upload-key.jks \
     -alias upload -keyalg RSA -keysize 2048 -validity 10000
   ```
   *(If you already have an upload keystore, reuse it — never overwrite an existing Play upload key.)*
2. **Export the Project ZIP** from AI Studio (or clone your private GitHub repository) onto your computer.
3. **Set Secrets ONLY in Your Terminal Session** (not inside source code or Git):
   ```bash
   export KEYSTORE_PATH="$HOME/secure-keys/my-upload-key.jks"
   read -s -p "Store password: " STORE_PASSWORD && echo && export STORE_PASSWORD
   read -s -p "Key password: " KEY_PASSWORD && echo && export KEY_PASSWORD
   ```
4. **Build Signed Release APK and Play Store AAB:**
   ```bash
   ./gradlew :app:assembleRelease :app:bundleRelease --no-configuration-cache
   ```
   Outputs:
   - `app/build/outputs/apk/release/app-release.apk`
   - `app/build/outputs/bundle/release/app-release.aab`
5. **Verify Signatures & Hashes Locally:**
   ```bash
   apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
   sha256sum app/build/outputs/apk/release/app-release.apk app/build/outputs/bundle/release/app-release.aab
   ```
6. **Upload `mapping.txt` to Play Console** (for R8 crash deobfuscation):
   - `app/build/outputs/mapping/release/mapping.txt` (current SHA-256: `7df9a9a3f99c78118d94fa502c73b91c6356cc97bd89ce366b5d026b000588f6`)
7. **Register Release SHA-1 & SHA-256 in Firebase Console** (`gen-lang-client-0423243904`) so Google Sign-In / Credential Manager & App Check work in the signed Release build.
8. **Clear passwords from terminal session:** `unset STORE_PASSWORD KEY_PASSWORD`

## Option B — AI Studio Settings Export
Use the AI Studio settings menu to generate a signed APK/AAB directly via the platform keystore flow when available, then verify the certificate fingerprint in Firebase Console before Google Play upload.

## Physical Device Checklist (Mission 69 & Mission 70 Live Verification)
Install the APK on a real Android phone and verify (record screenshots/screen recording/logs):
1. Open Mission 69 MP4 in ExoPlayer — verify smooth video playback.
2. Verify Audio & Video lip/timing synchronization (no stutter/drift).
3. Test **Pause**, **Resume**, and **Seek** forward/backward.
4. Run **Gallery Export** (zero-permission Scoped MediaStore).
5. Close the app and **independently reopen** the exported MP4 from the phone's Gallery / Files app.
